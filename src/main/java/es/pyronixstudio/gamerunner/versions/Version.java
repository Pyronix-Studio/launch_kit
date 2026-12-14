package es.pyronixstudio.gamerunner.versions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import es.pyronixstudio.gamerunner.DownloadHelper;
import es.pyronixstudio.gamerunner.HashUtil;
import es.pyronixstudio.gamerunner.LibraryResolver;
import es.pyronixstudio.gamerunner.MinecraftVersionsManager;
import es.pyronixstudio.gamerunner.Rutas;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.ArgumentJson;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.ArgumentJsonAdapter;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.ArgumentsJson;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.AssetsIndex;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.AssetsJsonIndex;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.Asset;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.DownloadInfo;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.VersionJson;

import java.io.File;
import java.io.FileReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Version {

    public static Version of(VersionInfo versionInfo, LibraryResolver libraryResolver) {
        return new Version(versionInfo, libraryResolver);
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
        if (libraryResolver != null) {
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
        this.inheritsFrom = resolveParent();
        this.jsonAssets = hasParent() ? null : loadJsonAssets(getAssetsJson());
    }

    private Version resolveParent() {
        String parentId = versionJson.inheritsFrom;
        if (parentId == null || parentId.isEmpty()) {
            return null;
        }
        VersionInfo parentInfo = MinecraftVersionsManager.VERSIONES.get(parentId);
        if (parentInfo == null) {
            return null;
        }
        Version parent = Version.of(parentInfo, libraryResolver);
        inheritFromParent(parent);
        return parent;
    }

    private void inheritFromParent(Version parent) {
        versionJson.assetIndex = parent.versionJson.assetIndex;
        ArgumentsJson childArguments = versionJson.arguments;
        if (childArguments != null) {
            childArguments.jvm.addAll(parent.versionJson.arguments.jvm);
            childArguments.game.addAll(parent.versionJson.arguments.game);
        }
    }

    public boolean checkAssetsAndLibsIntegrity() {
        System.out.println("Procesando versión: " + versionInfo.id);
        boolean clientSuccess = checkAndDownloadClient();
        boolean librariesSuccess = libraryResolver.checkAndDownloadLibraries(this);
        boolean resourcesSuccess = hasParent() || checkAndDownloadResources();
        return clientSuccess && librariesSuccess && resourcesSuccess;
    }

    private boolean checkAndDownloadClient() {
        if (versionJson.downloads == null || versionJson.downloads.client == null) {
            return true;
        }
        DownloadInfo clientDownload = versionJson.downloads.client;
        File clientJarLocal = clientJar.toFile();
        if (!clientJarLocal.exists()) {
            clientJarLocal = DownloadHelper.download(clientDownload.url, clientJar);
        }
        return clientJarLocal != null && HashUtil.sha1(clientJarLocal).equals(clientDownload.sha1);
    }

    private boolean checkAndDownloadResources() {
        if (Rutas.NO_CHECK_RESOURCES) {
            return true;
        }
        AssetsIndex assetsIndex = versionJson.assetIndex;
        if (assetsIndex == null) {
            return true;
        }
        boolean mapToResources = jsonAssets.mapToResources;
        List<Asset> assets = jsonAssets.assets;
        int countAssets = assets.size();
        for (int i = 0; i < countAssets; i++) {
            Asset asset = assets.get(i);
            Resource.of(asset).check(mapToResources);
            System.out.println(String.format("Checking Or Downloading Asset %s / %s", i + 1, countAssets));
        }
        return true;
    }

    private File getAssetsJson() {
        AssetsIndex assetsIndex = versionJson.assetIndex;
        if (assetsIndex == null) {
            return null;
        }
        Path assetsJsonPath = Rutas.ASSET_INDEX_FILE.apply(assetsIndex.id);
        File assetsJsonFile = assetsJsonPath.toFile();
        if (!assetsJsonFile.exists()) {
            assetsJsonFile.getParentFile().mkdirs();
            File downloaded = DownloadHelper.download(assetsIndex.url, assetsJsonPath);
            String sha1 = HashUtil.sha1(downloaded);
            if (sha1.equalsIgnoreCase(assetsIndex.sha1)) {
                return downloaded;
            }
        }
        return assetsJsonFile;
    }

    public boolean hasParent() {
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
            Map<String, Object> root = gson.fromJson(reader, Map.class);
            Map<String, Map<String, Object>> objects = (Map<String, Map<String, Object>>) root.get("objects");
            AssetsJsonIndex index = new AssetsJsonIndex();
            index.assets = new ArrayList<>();
            Object mapToResources = root.get("map_to_resources");
            index.mapToResources = mapToResources instanceof Boolean && (Boolean) mapToResources;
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
