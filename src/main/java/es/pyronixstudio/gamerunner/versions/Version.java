package es.pyronixstudio.gamerunner.versions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import es.pyronixstudio.gamerunner.*;
import es.pyronixstudio.gamerunner.LibraryResolver;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.*;

import java.io.File;
import java.io.FileReader;
import java.nio.file.Path;
import java.util.*;

public class Version {

    public static Version of(VersionInfo versionInfo, LibraryResolver LibraryResolver) {
        return new Version(versionInfo, LibraryResolver);
    }

    public static Version of(VersionInfo versionInfo) {
        return of(versionInfo, null);
    }

    private final VersionInfo versionInfo;
    public final Version inheritsFrom;
    public final VersionJson versionJson;
    public final Path clientJar;
    public final String mainClass;
    public AssetsJsonIndex jsonAssets;
    public LibraryResolver libraryResolver;

    private Version(VersionInfo versionInfo, LibraryResolver libraryResolver) {
        this(versionInfo);
        if(libraryResolver != null){
            this.libraryResolver = libraryResolver;
            checkAssetsAndLibsIntegrity();
        }

    }

    private Version(VersionInfo versionInfo) {
        this.versionInfo = versionInfo;
        this.versionJson = loadJsonVersion(getJsonFile());
        this.clientJar = Rutas.VERSION_CLIENT_JAR.apply(versionInfo.id);
        this.mainClass = versionJson.mainClass;
        this.libraryResolver = new LibraryResolver(this);
        this.inheritsFrom = manageParent();
        this.jsonAssets = !hasParent() ? loadJsonAssets(getAssetsJson()) : null;
    }

    //Función que agrega todo lo del padre a esta version para que "herede"
    private Version manageParent() {
        if (versionJson.inheritsFrom != null && !versionJson.inheritsFrom.isEmpty()) {
            VersionInfo padreInfo = MinecraftVersionsManager.versiones.get(versionJson.inheritsFrom);
            if (padreInfo != null) {
                Version padre = Version.of(padreInfo, libraryResolver);

                versionJson.assetIndex = padre.versionJson.assetIndex;

                //Minecraft Legacy version dont have argument section
                ArgumentsJson argumentModern = versionJson.arguments;
                if(argumentModern != null) {
                    versionJson.arguments.jvm.addAll(padre.versionJson.arguments.jvm);
                    versionJson.arguments.game.addAll(padre.versionJson.arguments.game);
                }

                return padre;
            }
        }
       return null;
    }

    public boolean checkAssetsAndLibsIntegrity() {
        System.out.println("Procesando versión: " + versionInfo.id);
        boolean clientSuccess = checkAndDownloadClient();
        boolean librariesSuccess = libraryResolver.checkAndDownloadLibraries(this);
        boolean resourcesSuccess = hasParent() ? true : checkAndDownloadResources(); //Hijos skipean assets checker and downloader
        return clientSuccess && librariesSuccess && resourcesSuccess;
    }

    private boolean checkAndDownloadClient() {
        if (versionJson.downloads == null || versionJson.downloads.client == null) return true;

        DownloadInfo clientDownload = versionJson.downloads.client;
        File clientJarLocal = clientJar.toFile();
        if (!clientJarLocal.exists()) {
            clientJarLocal = DownloadHelper.download(clientDownload.url, clientJar);
        }

        return clientJarLocal != null && HashUtil.sha1(clientJarLocal).equals(clientDownload.sha1);
    }

    private boolean checkAndDownloadResources() {
        if(Rutas.NO_CHECK_RESOURCES)
            return true;
        AssetsIndex assetsIndex = versionJson.assetIndex;
        if (assetsIndex == null) return true;
        boolean mapToResources = jsonAssets.mapToResources;
        List<Asset> assets = jsonAssets.assets;
        int countAssets = assets.size();
        for(int i = 0; i < countAssets; i++){
            Asset asset = assets.get(i);
            Resource resource = Resource.of(asset);
            resource.check(mapToResources);
            System.out.println(String.format("Checking Or Downloading Asset %s / %s", i+1, countAssets));
        }

        return true;
    }



    private File getAssetsJson() {
        AssetsIndex assetsIndex = versionJson.assetIndex;
        if (assetsIndex == null) return null;
        Path assetsJsonPath = Rutas.ASSET_INDEX_FILE.apply(assetsIndex.id);
        File assetsJsonFile = assetsJsonPath.toFile();
        if (!assetsJsonFile.exists()) {
            assetsJsonFile.getParentFile().mkdirs();
            File downloaded = DownloadHelper.download(assetsIndex.url, assetsJsonPath);
            String sha1 = HashUtil.sha1(downloaded);
            if (sha1.equalsIgnoreCase(assetsIndex.sha1))
                return downloaded;
        }
        return assetsJsonFile;
    }

    public boolean hasParent(){
        return inheritsFrom != null;
    }

    private File getJsonFile() {
        Path jsonVersionPath = Rutas.VERSION_JSON_FILE.apply(versionInfo.id);
        if (jsonVersionPath.toFile().exists()) {
            return jsonVersionPath.toFile();
        }
        jsonVersionPath.toFile().getParentFile().mkdirs();
        return DownloadHelper.download(versionInfo.json_url, jsonVersionPath);
    }

    private VersionJson loadJsonVersion(File file) {
        try (FileReader reader = new FileReader(file)) {
            Gson gson = new GsonBuilder()
                    .registerTypeAdapter(ArgumentJson.class, new ArgumentJsonAdapter())
                    .create();
            return gson.fromJson(reader, VersionJson.class);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }

    private AssetsJsonIndex loadJsonAssets(File file) {
        try (FileReader reader = new FileReader(file)) {
            Gson gson = new GsonBuilder().create();

            // Parseamos el JSON como un Map
            Map<String, Map<String, Map<String, Object>>> root = gson.fromJson(reader, Map.class);
            Map<String, Map<String, Object>> objects = root.get("objects");

            AssetsJsonIndex index = new AssetsJsonIndex();
            index.assets = new ArrayList<>();
            // Leer map_to_resources correctamente
            Object mtr = root.get("map_to_resources");
            index.mapToResources = mtr instanceof Boolean ? (Boolean) mtr : false;
            for (Map.Entry<String, Map<String, Object>> entry : objects.entrySet()) {
                Asset asset = new Asset();
                asset.partialUrl = entry.getKey();
                asset.hash = (String) entry.getValue().get("hash");
                index.assets.add(asset);
            }

            return index;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
