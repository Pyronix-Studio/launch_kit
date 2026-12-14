package es.pyronixstudio.gamerunner;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

public final class Rutas {
    private static final Map<String, String> ARGUMENTOS = MinecraftLaunch.argumentos;

    public static final String CLIENT_ID = "dde22f3c-43ae-4c60-9921-8b5abd41f104";
    public static final Set<String> SCOPES = Set.of("offline_access XboxLive.signin");
    public static final String REDIRECT_URL = "http://localhost:3000";

    public static final String VERSION_MANIFEST_URL = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
    private static final String RESOURCES_URL_BASE = "https://resources.download.minecraft.net/";
    public static final String LIBRARY_URL_MOJANG = "https://libraries.minecraft.net/";

    public static String MINECRAFT_VERSION = ARGUMENTOS.getOrDefault("mcv", "1.21.4");
    public static boolean NO_CHECK_RESOURCES = Boolean.parseBoolean(ARGUMENTOS.getOrDefault("noChecking", "false"));

    public static final Path WORK_DIR = Path.of(ARGUMENTOS.getOrDefault("workDir", "."));
    public static final Path GAME_DIR = WORK_DIR.resolve(ARGUMENTOS.getOrDefault("gameDir", "."));
    public static final Path JAVA_DIR = WORK_DIR.resolve(ARGUMENTOS.getOrDefault("javaDir", System.getProperty("java.home")));
    public static final Path JAVA_EXECUTABLE_FILE = JAVA_DIR.resolve("bin").resolve(MinecraftLaunch.OS.isWindows() ? "java.exe" : "java");

    public static final String MAX_RAM = ARGUMENTOS.get("maxRam");
    public static final String CUSTOM_JVM_ARGS = ARGUMENTOS.getOrDefault("customJvm", "");
    public static final String PLAYER_NAME = ARGUMENTOS.getOrDefault("playerName", "Player");
    public static final boolean OFFLINE = Boolean.parseBoolean(ARGUMENTOS.getOrDefault("offline", "false"));

    public static final Path LIBRARY_DIR = WORK_DIR.resolve("libraries");
    public static final Function<Path, Path> LIBRARY_FILE = LIBRARY_DIR::resolve;

    public static final Path ASSETS_FOLDER = WORK_DIR.resolve("assets");
    public static final Path LEGACY_RESOURCE_FOLDER = GAME_DIR.resolve("resources");
    public static final Function<String, Path> ASSET_INDEX_FILE = index -> ASSETS_FOLDER.resolve("indexes").resolve(String.format("%s.json", index));
    public static final Function<String, String> ASSET_PATH_FORMAT = hash -> String.format("%s/%s", hash.substring(0, 2), hash);
    public static final Function<String, Path> ASSET_FILE = hash -> ASSETS_FOLDER.resolve("objects").resolve(ASSET_PATH_FORMAT.apply(hash));
    public static final Function<String, String> URL_RESOURCES = hash -> String.format("%s/%s", RESOURCES_URL_BASE, ASSET_PATH_FORMAT.apply(hash));

    public static final Path VERSIONS_FOLDER = WORK_DIR.resolve("versions");
    public static final Function<String, Path> SPECIFIC_VERSION_FOLDER = VERSIONS_FOLDER::resolve;
    public static final Function<String, Path> VERSION_CLIENT_JAR = idVersion -> SPECIFIC_VERSION_FOLDER.apply(idVersion).resolve(String.format("%s.jar", idVersion));
    public static final Function<String, Path> VERSION_JSON_FILE = version -> SPECIFIC_VERSION_FOLDER.apply(version).resolve(String.format("%s.json", version));

    public static final Function<String, UUID> OFFLINE_UUID = name -> UUID.nameUUIDFromBytes(String.format("OfflinePlayer:%s", name).getBytes(StandardCharsets.UTF_8));

    private Rutas() {
    }
}
