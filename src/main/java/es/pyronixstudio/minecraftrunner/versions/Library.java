package es.pyronixstudio.minecraftrunner.versions;

import es.pyronixstudio.minecraftrunner.*;
import es.pyronixstudio.minecraftrunner.versions.jsonhelpers.DownloadInfo;
import es.pyronixstudio.minecraftrunner.versions.jsonhelpers.LibraryJson;
import es.pyronixstudio.minecraftrunner.versions.jsonhelpers.Rule;

import java.io.File;
import java.nio.file.Path;

public class Library {

    private final Path path;
    private final String sha1;
    private final int size;
    private final String url;

    private Library(Path path, String sha1, int size, String url) {
        this.path = path;
        this.sha1 = sha1;
        this.size = size;
        this.url = url;
    }

    public Path check() {
        Path ruta = Rutas.LIBRARY_FILE.apply(path);
        File library = ruta.toFile();

        if (!library.exists() || !HashUtil.sha1(library).equals(sha1)) {
            library.getParentFile().mkdirs();
            DownloadHelper.download(url, ruta);
            return ruta.toAbsolutePath();
        }

        if (library.exists() && HashUtil.sha1(library).equals(sha1)) {
            return ruta.toAbsolutePath();
        }
        return null;
    }


    public static Library of(LibraryJson json) {
        if (!isAllowed(json)) return null;

        DownloadInfo download = null;

        String os = MinecraftLaunch.OS.name;
        if (json.natives != null && json.natives.containsKey(os) && json.downloads.classifiers != null) {
            String classifierKey = json.natives.get(os);
            download = json.downloads.classifiers.get(classifierKey);
        }

        if (download == null && json.downloads.artifact != null) {
            download = json.downloads.artifact;
        }

        if (download == null) return null;

        return new Library(Path.of(download.path), download.sha1, download.size, download.url);
    }

    private static boolean isAllowed(LibraryJson json) {
        if (json.rules == null || json.rules.length == 0) {
            return true;
        }

        String os = MinecraftLaunch.OS.name;

        boolean foundApplicableRule = false;


        for (Rule rule : json.rules) {
            if (rule.os != null) {
                if (!rule.os.name.equalsIgnoreCase(os)) {
                    continue;
                }
            }
            foundApplicableRule = true;
            if ("disallow".equalsIgnoreCase(rule.action)) {
                return false;
            }
        }

        return foundApplicableRule;
    }


}
