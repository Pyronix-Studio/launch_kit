package es.pyronixstudio.launch_kit.versions;

import es.pyronixstudio.launch_kit.DownloadHelper;
import es.pyronixstudio.launch_kit.HashUtil;
import es.pyronixstudio.launch_kit.MinecraftLaunch;
import es.pyronixstudio.launch_kit.Rutas;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.DownloadInfo;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.LibraryJson;

import java.util.Arrays;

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

        if (!library.exists() || (sha1 != null && !HashUtil.sha1(library).equals(sha1))) {
            library.getParentFile().mkdirs();
            DownloadHelper.download(url, ruta);
        }


        return ruta;
    }


    public static Library of(LibraryJson json) {
        if (!isAllowed(json)) return null;

        DownloadInfo download = null;

        String os = MinecraftLaunch.OS.name;
        if (json.natives != null && json.natives.containsKey(os) && json.downloads.classifiers != null) {
            String classifierKey = json.natives.get(os);
            download = json.downloads.classifiers.get(classifierKey);
        }

        if (download == null && json.downloads != null && json.downloads.artifact != null) {
            download = json.downloads.artifact;
        }

        if (download == null) return null;

        return new Library(Path.of(download.path), download.sha1, download.size, download.url);
    }

    private static boolean isAllowed(LibraryJson json) {
        if (json.rules == null || json.rules.length == 0) {
            return true;
        }
        return RuleMatcher.isAllowed(Arrays.asList(json.rules));
    }


}
