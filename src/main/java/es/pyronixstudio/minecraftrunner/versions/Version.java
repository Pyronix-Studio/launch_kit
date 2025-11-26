package es.pyronixstudio.minecraftrunner.versions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import es.pyronixstudio.minecraftrunner.*;
import es.pyronixstudio.minecraftrunner.versions.jsonhelpers.*;

import java.io.File;
import java.io.FileReader;
import java.nio.file.Path;
import java.util.*;

public class Version {

    public static Version of(VersionInfo versionInfo) {
        return new Version(versionInfo);
    }

    private final VersionInfo versionInfo;
    public final Version inheritsFrom;
    public final VersionJson versionJson;
    private final Path clientJar;
    public final String mainClass;
    public AssetsJsonIndex jsonAssets;
    public List<Path> librariesPaths = new ArrayList<>();
    public final Set<File> nativesLib = new HashSet<>();
    private Version(VersionInfo versionInfo) {
        this.versionInfo = versionInfo;
        this.versionJson = loadJsonVersion(getJsonFile());
        this.clientJar = Rutas.VERSION_CLIENT_JAR.apply(versionInfo.id);

        // Manejo de versiones heredadas
        Version padre = null;
        if (versionJson.inheritsFrom != null && !versionJson.inheritsFrom.isEmpty()) {
            VersionInfo padreInfo = MinecraftVersionsManager.versiones.get(versionJson.inheritsFrom);
            if (padreInfo != null) {
                padre = Version.of(padreInfo);
                padre.checkAssetsAndLibsIntegrity();
            }
        }
        this.inheritsFrom = padre;
        this.jsonAssets = loadJsonAssets(getAssetsJson());
        manageParent();
        this.mainClass = versionJson.mainClass;
    }

    //Función que agrega todo lo del padre a esta version para que "herede"
    private void manageParent() {
        if (inheritsFrom == null)
            return;
        versionJson.assetIndex = inheritsFrom.versionJson.assetIndex;
        librariesPaths.addAll(inheritsFrom.librariesPaths);
        versionJson.arguments.jvm.addAll(inheritsFrom.versionJson.arguments.jvm);
        versionJson.arguments.game.addAll(inheritsFrom.versionJson.arguments.game);
        nativesLib.addAll(inheritsFrom.nativesLib);
    }

    public boolean checkAssetsAndLibsIntegrity() {
        System.out.println("Procesando versión: " + versionInfo.id);
        boolean clientSuccess = checkAndDownloadClient();
        boolean librariesSuccess = checkAndDownloadLibraries();
        boolean resourcesSuccess = inheritsFrom != null ? true : checkAndDownloadResources(); //Hijos skipean assets checker and downloader
        return clientSuccess && librariesSuccess && resourcesSuccess;
    }

    // Genera classpath evitando librerías duplicadas
    public String generateLibrariesClassPath() {
        String separador = File.pathSeparator;
        StringBuilder buffer = new StringBuilder();
        buffer.append(clientJar.toAbsolutePath());
        buffer.append(separador);

        // Filtramos duplicadas
        List<Path> filteredLibs = getFilteredLibrariesPaths();

        for (int i = 0; i < filteredLibs.size(); i++) {
            buffer.append(filteredLibs.get(i).toAbsolutePath());
            if (i != filteredLibs.size() - 1) {
                buffer.append(separador);
            }
        }
        return buffer.toString();
    }

    private List<Path> getFilteredLibrariesPaths() {
        Map<String, Path> uniqueLibs = new HashMap<>();

        for (Path libPath : librariesPaths) {
            String fileName = libPath.getFileName().toString();

            // Extraemos la parte base: nombre sin versión ni sufijo
            String baseName = fileName.replaceAll("-\\d+(\\.\\d+)*([\\.-][^\\-]+)?\\.jar$", "");

            // Evitar substring si baseName ya cubre todo
            String versionAndSuffix = "";
            if (fileName.length() > baseName.length() + 4) { // +4 por ".jar"
                versionAndSuffix = fileName.substring(baseName.length(), fileName.length() - 4);
            }

            // Separar versión y sufijo
            String versionPart = versionAndSuffix;
            String suffixPart = "";
            int dashIndex = versionAndSuffix.indexOf('-', versionAndSuffix.indexOf('.') + 1);
            if (dashIndex != -1) {
                versionPart = versionAndSuffix.substring(0, dashIndex);
                suffixPart = versionAndSuffix.substring(dashIndex);
            }

            // Clave única: base + sufijo
            String key = baseName + suffixPart;

            if (uniqueLibs.containsKey(key)) {
                String existing = uniqueLibs.get(key).getFileName().toString();

                String existingVersionAndSuffix = "";
                if (existing.length() > baseName.length() + 4) {
                    existingVersionAndSuffix = existing.substring(baseName.length(), existing.length() - 4);
                }

                int existingDashIndex = existingVersionAndSuffix.indexOf('-', existingVersionAndSuffix.indexOf('.') + 1);
                String existingVersionPart = existingVersionAndSuffix;
                if (existingDashIndex != -1) {
                    existingVersionPart = existingVersionAndSuffix.substring(0, existingDashIndex);
                }

                if (compareVersion(versionPart, existingVersionPart) > 0) {
                    uniqueLibs.put(key, libPath);
                }
            } else {
                uniqueLibs.put(key, libPath);
            }
        }

        return new ArrayList<>(uniqueLibs.values());
    }
    // Compara versiones de nombres de archivo tipo "asm-9.6.jar"
    private int compareVersion(String a, String b) {
        String vA = a.replaceAll("^.*-(\\d+(\\.\\d+)*).*\\.jar$", "$1");
        String vB = b.replaceAll("^.*-(\\d+(\\.\\d+)*).*\\.jar$", "$1");

        String[] partsA = vA.split("\\.");
        String[] partsB = vB.split("\\.");

        int len = Math.max(partsA.length, partsB.length);
        for (int i = 0; i < len; i++) {
            int pA = i < partsA.length ? Integer.parseInt(partsA[i]) : 0;
            int pB = i < partsB.length ? Integer.parseInt(partsB[i]) : 0;
            if (pA != pB) return pA - pB;
        }
        return 0;
    }

    private boolean checkAndDownloadResources() {
        AssetsIndex assetsIndex = versionJson.assetIndex;
        if (assetsIndex == null) return true;
        for (Asset asset : jsonAssets.assets) {
            Resource resource = Resource.of(asset);
            resource.check();
        }
        return true;
    }

    private boolean checkAndDownloadLibraries() {
        if (versionJson.libraries == null) return true;
        for (LibraryJson libJson : versionJson.libraries) {
            Library library = Library.of(libJson);
            if (library == null)
                continue;
            Path libPath = library.check();
            if (libPath != null){
                librariesPaths.add(libPath);
                checkIfNative(libPath.toFile());
            }

        }
        return true;
    }

    private File getAssetsJson() {
        AssetsIndex assetsIndex = versionJson.assetIndex;
        if (assetsIndex == null) return null;
        Path assetsJsonPath = Rutas.ASSET_INDEX_FILE.apply(assetsIndex.id);
        File assetsJsonFile = assetsJsonPath.toFile();
        if (!assetsJsonFile.exists()) {
            File downloaded = DownloadHelper.download(assetsIndex.url, assetsJsonPath);
            String sha1 = HashUtil.sha1(downloaded);
            if (sha1.equalsIgnoreCase(assetsIndex.sha1))
                return downloaded;
        }
        return assetsJsonFile;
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

    private void checkIfNative(File lib) {
        String name = lib.getName().toLowerCase();
        if (!name.contains("native"))
            return;

        OS actualOS = MinecraftLaunch.OS;
        String osName = actualOS.name;
        String arch = actualOS.arch;

        // Mapear nombres de OS a los que usan los JAR
        switch (osName) {
            case "osx": osName = "macos"; break;
            case "windows": osName = "windows"; break;
            case "linux": osName = "linux"; break;
            default: return; // OS desconocido
        }

        // Comprobamos que el archivo corresponda al OS
        if (!name.contains(osName))
            return;

        // Determinar arquitectura del JAR
        String jarArch = null;
        if (name.contains("arm64")) jarArch = "arm64";
        else if (name.contains("x86_64")) jarArch = "x86_64";
        else if (name.contains("x86")) jarArch = "x86";
        else jarArch = "x86_64"; // Sin arch en nombre → asumimos 64 bits

        // Solo aceptamos si coincide con la arch del sistema
        if (!arch.equals(jarArch))
            return;

        // Archivo válido para este OS/arch
        System.out.println("Native compatible encontrado: " + lib.getName());

        nativesLib.add(lib);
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
        if (inheritsFrom != null)
            return null;
        try (FileReader reader = new FileReader(file)) {
            Gson gson = new GsonBuilder().create();

            // Parseamos el JSON como un Map
            Map<String, Map<String, Map<String, Object>>> root = gson.fromJson(reader, Map.class);
            Map<String, Map<String, Object>> objects = root.get("objects");

            AssetsJsonIndex index = new AssetsJsonIndex();
            index.assets = new ArrayList<>();

            for (Map.Entry<String, Map<String, Object>> entry : objects.entrySet()) {
                Asset asset = new Asset();
                asset.partialUrl = entry.getKey(); // la ruta
                asset.hash = (String) entry.getValue().get("hash");
                // Si quieres, puedes mapear size también, agregando un campo en Asset
                index.assets.add(asset);
            }

            return index;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
