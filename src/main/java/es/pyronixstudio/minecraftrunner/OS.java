package es.pyronixstudio.minecraftrunner;

public class OS {

    public final String name = detectOS();
    public final String arch = getNormalizedArch();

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


}
