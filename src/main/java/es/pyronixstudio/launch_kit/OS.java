package es.pyronixstudio.launch_kit;

import es.pyronixstudio.launch_kit.versions.jsonhelpers.OsVersionRange;

public class OS {

    public final String name = detectOS();
    public final String arch = getNormalizedArch();
    public final String runtimeVersion = detectVersion();
    public String version;
    public OsVersionRange versionRange;

    public boolean isWindows(){
        return name.equals("windows");
    }


    public static String detectOS() {
        String osName = System.getProperty("os.name").toLowerCase();

        if (osName.contains("win")) {
            return "windows";
        } else if (osName.contains("mac")) {
            return "osx";
        } else if (osName.contains("nux") || osName.contains("nix")) {
            return "linux";
        } else {
            return "unknown";
        }
    }

    public static String getNormalizedArch() {
        String arch = System.getProperty("os.arch").toLowerCase();

        if (arch.contains("amd64") || arch.contains("x86_64"))
            return "x86_64";

        if (arch.contains("x86") || arch.contains("i386") || arch.contains("i486"))
            return "x86";

        if (arch.contains("aarch64") || arch.contains("arm64"))
            return "arm64";

        if (arch.contains("arm"))
            return "arm";

        return arch;
    }

    public static String detectVersion() {
        String version = System.getProperty("os.version");
        if (version == null) {
            return "";
        }
        String osName = System.getProperty("os.name", "").toLowerCase();
        if (!osName.contains("win")) {
            return version;
        }
        try {
            Process process = new ProcessBuilder("cmd", "/c", "ver").start();
            String output = new String(process.getInputStream().readAllBytes()).trim();
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d+\\.\\d+\\.\\d+(?:\\.\\d+)?)").matcher(output);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (Exception ignored) {
        }
        return version;
    }
}
