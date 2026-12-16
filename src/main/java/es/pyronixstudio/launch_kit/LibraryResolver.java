package es.pyronixstudio.launch_kit;

import es.pyronixstudio.launch_kit.versions.Library;
import es.pyronixstudio.launch_kit.versions.Version;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.LibraryJson;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.VersionJson;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class LibraryResolver {
    private final Version versionInvoker;
    private final Path clientInvokerJar;
    private final List<Path> librariesPaths = new ArrayList<>();
    public final Set<File> nativesLib = new HashSet<>();

    public LibraryResolver(Version versionInvoker) {
        this.versionInvoker = versionInvoker;
        this.clientInvokerJar = versionInvoker.clientJar;
    }

    public Path classPathFile(UUID runtimeUUID) {
        File file = clientInvokerJar.getParent().resolve(String.format("argument-%s.txt", runtimeUUID)).toFile();
        try (FileWriter fw = new FileWriter(file)) {
            fw.write(generateLibrariesClassPathLegacy());
        } catch (IOException e) {
            e.printStackTrace();
        }
        return file.toPath().toAbsolutePath();
    }

    public String generateLibrariesClassPathLegacy() {
        System.out.println("Generating ClassPath...");
        String separator = File.pathSeparator;
        StringBuilder buffer = new StringBuilder();
        File clientJar = resolveClientJar();
        buffer.append(clientJar.toPath().toAbsolutePath());
        buffer.append(separator);
        List<Path> filteredLibs = getFilteredLibrariesPaths();
        for (int i = 0; i < filteredLibs.size(); i++) {
            buffer.append(filteredLibs.get(i).toAbsolutePath());
            if (i != filteredLibs.size() - 1) {
                buffer.append(separator);
            }
        }
        return buffer.toString();
    }

    private File resolveClientJar() {
        File clientJar = clientInvokerJar.toFile();
        boolean clientJarExist = clientJar.exists();
        if ((!clientJarExist || clientJar.length() == 0) && versionInvoker.hasParent()) {
            clientJar = versionInvoker.inheritsFrom.clientJar.toFile();
            System.out.println(clientJarExist ? "Client Jar detected but has 0 bytes so Ignoring it Using Parent Client Jar!" : "No Client Jar detected! Using Parent Client Jar.");
        }
        return clientJar;
    }

    private List<Path> getFilteredLibrariesPaths() {
        Map<String, Path> uniqueLibs = new HashMap<>();
        for (Path libPath : librariesPaths) {
            String fileName = libPath.getFileName().toString();
            String baseName = fileName.replaceAll("-\\d+(\\.\\d+)*([\\.-][^\\-]+)?\\.jar$", "");
            String versionAndSuffix = "";
            if (fileName.length() > baseName.length() + 4) {
                versionAndSuffix = fileName.substring(baseName.length(), fileName.length() - 4);
            }
            String versionPart = versionAndSuffix;
            String suffixPart = "";
            int dashIndex = versionAndSuffix.indexOf('-', versionAndSuffix.indexOf('.') + 1);
            if (dashIndex != -1) {
                versionPart = versionAndSuffix.substring(0, dashIndex);
                suffixPart = versionAndSuffix.substring(dashIndex);
            }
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
                if (pA != pB) {
                    return Math.abs(pA) - Math.abs(pB);
                }
            }
        } catch (Exception e) {
            System.err.println("Se produjo un error al comparar versiones ignorando, si lanza lanza...");
        }
        return 0;
    }

    public boolean checkAndDownloadLibraries(Version version) {
        VersionJson versionJson = version.versionJson;
        if (versionJson.libraries == null) {
            return true;
        }
        for (LibraryJson libJson : versionJson.libraries) {
            libJson.adaptMavenToArtifact();
            Library library = Library.of(libJson);
            if (library == null) {
                continue;
            }
            Path libPath = library.check();
            if (libPath != null) {
                librariesPaths.add(libPath);
                checkIfNative(libPath.toFile());
            }
        }
        return true;
    }

    private void checkIfNative(File lib) {
        String name = lib.getName().toLowerCase();
        if (!name.contains("native")) {
            return;
        }
        OS actualOS = MinecraftLaunch.OS;
        String osName = actualOS.name;
        String arch = actualOS.arch;
        switch (osName) {
            case "osx":
                osName = "macos";
                break;
            case "windows":
                osName = "windows";
                break;
            case "linux":
                osName = "linux";
                break;
            default:
                return;
        }
        if (!name.contains(osName)) {
            return;
        }
        String jarArch;
        if (name.contains("arm64")) {
            jarArch = "arm64";
        } else if (name.contains("x86_64")) {
            jarArch = "x86_64";
        } else if (name.contains("x86")) {
            jarArch = "x86";
        } else {
            jarArch = "x86_64";
        }
        if (!arch.equals(jarArch)) {
            return;
        }
        System.out.println("Valid native lib found: " + lib.getName());
        nativesLib.add(lib);
    }
}
