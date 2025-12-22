package es.pyronixstudio.gamerunner;

import es.pyronixstudio.gamerunner.versions.Library;
import es.pyronixstudio.gamerunner.versions.Version;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.LibraryJson;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.VersionJson;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

public class LibraryResolver {
    private Version versionInvoker;
    private Path clientInvokerJar;
    private final List<Path> librariesPaths = new ArrayList<>();
    public final Set<File> nativesLib = new HashSet<>();

    public LibraryResolver(Version versionInvoker){
        this.versionInvoker = versionInvoker;
        this.clientInvokerJar = versionInvoker.clientJar;
    }

    //En versiones modernas lo pasamos a un fichero para evitar problemas de caracteres largos en windows.
    public Path classPathFile(UUID runtimeUUID){
        File file = clientInvokerJar.getParent().resolve(String.format("argument-%s.txt",runtimeUUID)).toFile();
        // Escribir el archivo
        try (FileWriter fw = new FileWriter(file)) {
            fw.write(generateLibrariesClassPathLegacy());
        } catch (IOException e) {
           e.printStackTrace();
        }
        return file.toPath().toAbsolutePath();
    }

    public String generateLibrariesClassPathLegacy() {
        System.out.println("Generating ClassPath...");
        String separador = File.pathSeparator;
        StringBuilder buffer = new StringBuilder();
        File clientJar = clientInvokerJar.toFile();
        //Some Loaders like fabric crash becasuse his client is in other path.

        boolean clientJarExist = clientJar.exists();
        if((!clientJarExist || clientJar.length() == 0) && versionInvoker.hasParent()){
            clientJar = versionInvoker.inheritsFrom.clientJar.toFile();
            System.out.println(clientJarExist ? "Client Jar detected but has 0 bytes so Ignoring it Using Parent Client Jar!" : "No Client Jar detected! Using Parent Client Jar.");
        }

        buffer.append(clientJar.toPath().toAbsolutePath());
        buffer.append(separador);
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
                String existingVersionPart = getVersionPart(existing, baseName);
                if (compareVersion(versionPart, existingVersionPart) > 0) {
                    uniqueLibs.put(key, libPath);
                }
            } else {
                uniqueLibs.put(key, libPath);
            }
        }

        return new ArrayList<>(uniqueLibs.values());
    }

    private static String getVersionPart(String existing, String baseName) {
        String existingVersionAndSuffix = "";
        if (existing.length() > baseName.length() + 4) {
            existingVersionAndSuffix = existing.substring(baseName.length(), existing.length() - 4);
        }

        int existingDashIndex = existingVersionAndSuffix.indexOf('-', existingVersionAndSuffix.indexOf('.') + 1);
        String existingVersionPart = existingVersionAndSuffix;
        if (existingDashIndex != -1) {
            existingVersionPart = existingVersionAndSuffix.substring(0, existingDashIndex);
        }

        return existingVersionPart;
    }

    // Compara versiones de nombres de archivo tipo "asm-9.6.jar"
    private int compareVersion(String a, String b) {
        String vA = a.replaceAll("^.*-(\\d+(\\.\\d+)*).*\\.jar$", "$1");
        String vB = b.replaceAll("^.*-(\\d+(\\.\\d+)*).*\\.jar$", "$1");

        String[] partsA = vA.split("\\.");
        String[] partsB = vB.split("\\.");
        try {
            int len = Math.max(partsA.length, partsB.length);
            for (int i = 0; i < len; i++) {
                int pA = i < partsA.length ? Integer.parseInt(partsA[i]) : 0;
                int pB = i < partsB.length ? Integer.parseInt(partsB[i]) : 0;
                if (pA != pB) return Math.abs(pA) - Math.abs(pB);
            }
        }catch (Exception e){
            System.err.println("Se produjo un error al comparar versiones ignorando, si lanza lanza...");
        }
        return 0;
    }


    public boolean checkAndDownloadLibraries(Version version) {
        VersionJson versionJson = version.versionJson;
        if (versionJson.libraries == null) return true;
        for (LibraryJson libJson : versionJson.libraries) {
            libJson.adaptMavenToArtifact(); // convierte Maven en downloads.artifact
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

    private void checkIfNative(File lib) {
        String name = lib.getName().toLowerCase();
        if (!name.contains("native"))
            return;

        OS actualOS = MinecraftLaunch.OS;
        String osName = actualOS.name;
        String arch = actualOS.arch;

        switch (osName) {
            case "osx": osName = "macos"; break;
            case "windows": osName = "windows"; break;
            case "linux": osName = "linux"; break;
            default: return; // OS desconocido
        }

        if (!name.contains(osName))
            return;

        String jarArch = null;
        if (name.contains("arm64")) jarArch = "arm64";
        else if (name.contains("x86_64")) jarArch = "x86_64";
        else if (name.contains("x86")) jarArch = "x86";
        else jarArch = "x86_64";

        if (!arch.equals(jarArch))
            return;

        System.out.println("Valid native lib found: " + lib.getName());

        nativesLib.add(lib);
    }



}
