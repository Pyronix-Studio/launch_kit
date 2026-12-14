package es.pyronixstudio.gamerunner.versions;

import es.pyronixstudio.gamerunner.ExtractHelper;
import es.pyronixstudio.gamerunner.Rutas;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.ArgumentJson;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.VersionJson;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class VersionRunner {

    public static void run(Version version, String userName, String token, UUID uuid) {
        new VersionRunner(version, userName, token, uuid).run();
    }

    private final Version version;
    private final Map<String, String> gameArguments = new HashMap<>();
    private final Map<String, String> jvmArguments = new HashMap<>();
    private final String username;
    private final String token;
    private final UUID uuid;
    private final boolean legacyVersion;
    private final List<String> finalArgumentToStart = new ArrayList<>();
    private final Path nativePath;
    private final UUID runtimeUUID = UUID.randomUUID();

    private VersionRunner(Version version, String userName, String token, UUID uuid) {
        this.version = version;
        this.username = userName;
        this.token = token;
        this.uuid = uuid == null ? Rutas.OFFLINE_UUID.apply(userName) : uuid;
        this.nativePath = Rutas.SPECIFIC_VERSION_FOLDER.apply(version.versionJson.id).resolve(String.format("natives-%s", runtimeUUID));
        this.legacyVersion = version.versionJson.arguments == null;
    }

    private void run() {
        finalArgumentToStart.add(Rutas.JAVA_EXECUTABLE_FILE.toAbsolutePath().toString());
        addCustomJvmArgs();
        generateArguments();
        ensureMemoryArg();
        extractNatives();

        if (finalArgumentToStart.isEmpty()) {
            System.err.println("Hay un error al generar los argumentos");
            System.exit(-1);
        }

        writeArgumentsFile();
        launchProcess();
    }

    private void generateArguments() {
        VersionJson json = version.versionJson;
        prepareCommonArguments(json);
        if (legacyVersion) {
            appendLegacyArguments();
            return;
        }
        appendModernArguments(json);
    }

    private void prepareCommonArguments(VersionJson json) {
        addJvmArgument("natives_directory", nativePath.toAbsolutePath());
        addJvmArgument("launcher_name", "PyronixLauncher");
        addJvmArgument("launcher_version", "21");
        if (!legacyVersion) {
            addJvmArgument("classpath", String.format("@%s", version.libraryResolver.classPathFile(runtimeUUID)));
        }
        addJvmArgument("library_directory", Rutas.LIBRARY_DIR.toAbsolutePath());
        if (version.hasParent()) {
            addJvmArgument("version_name", version.inheritsFrom.versionJson.id);
        }
        addJvmArgument("classpath_separator", File.pathSeparator);

        addGameArgument("auth_player_name", username);
        addGameArgument("version_name", json.id);
        addGameArgument("game_directory", Rutas.GAME_DIR.toAbsolutePath());
        addGameArgument("assets_root", Rutas.ASSETS_FOLDER.toAbsolutePath());
        addGameArgument("assets_index_name", json.assetIndex.id);
        addGameArgument("auth_uuid", uuid);
        addGameArgument("auth_access_token", token == null ? "0" : token);
        addGameArgument("auth_session", token == null ? "0" : token);
        addGameArgument("clientid", Rutas.CLIENT_ID);
        addGameArgument("auth_xuid", "0");
        addGameArgument("user_type", token == null ? "offline" : "msa");
        addGameArgument("version_type", json.type);
    }

    private void appendModernArguments(VersionJson json) {
        for (ArgumentJson arg : json.arguments.jvm) {
            if (!RuleMatcher.isAllowed(arg.rules)) {
                continue;
            }
            arg.getAllValues().forEach(value -> finalArgumentToStart.add(replaceVariables(value, jvmArguments)));
        }
        boolean userSetMemory = Rutas.MAX_RAM != null && !Rutas.MAX_RAM.isBlank();
        if (json.arguments.defaultUserJvm != null) {
            for (ArgumentJson arg : json.arguments.defaultUserJvm) {
                if (!RuleMatcher.isAllowed(arg.rules)) {
                    continue;
                }
                arg.getAllValues().forEach(value -> {
                    String resolved = replaceVariables(value, jvmArguments);
                    if ((resolved.startsWith("-Xms") || resolved.startsWith("-Xmx")) && userSetMemory) {
                        return;
                    }
                    finalArgumentToStart.add(resolved);
                });
            }
        }
        finalArgumentToStart.add(version.mainClass);
        for (ArgumentJson arg : json.arguments.game) {
            if (!RuleMatcher.isAllowed(arg.rules)) {
                continue;
            }
            arg.getAllValues().forEach(value -> finalArgumentToStart.add(replaceVariables(value, gameArguments)));
        }
    }

    private void appendLegacyArguments() {
        addGameArgument("user_properties", "{}");
        addGameArgument("game_assets", Rutas.LEGACY_RESOURCE_FOLDER.toAbsolutePath());
        addJvmArgument("classpath", version.libraryResolver.generateLibrariesClassPathLegacy());

        finalArgumentToStart.add(String.format("-Djava.library.path=%s", jvmArguments.get("${natives_directory}")));
        finalArgumentToStart.add(String.format("-Djna.tmpdir=%s", jvmArguments.get("${natives_directory}")));
        finalArgumentToStart.add(String.format("-Dorg.lwjgl.system.SharedLibraryExtractPath=%s", jvmArguments.get("${natives_directory}")));
        finalArgumentToStart.add(String.format("-Dio.netty.native.workdir=%s", jvmArguments.get("${natives_directory}")));
        finalArgumentToStart.add("-cp");
        finalArgumentToStart.add(jvmArguments.get("${classpath}"));
        finalArgumentToStart.add(version.mainClass);

        String arg = replaceVariables(version.versionJson.minecraftArguments, gameArguments);
        finalArgumentToStart.addAll(Arrays.asList(arg.split(" ")));
    }


    private void addJvmArgument(String key, Object value) {
        jvmArguments.put(argumentKeyFormat(key), value.toString());
    }

    private void addGameArgument(String key, Object value) {
        gameArguments.put(argumentKeyFormat(key), value.toString());
    }

    private String argumentKeyFormat(String key) {
        return String.format("${%s}", key);
    }

    private String replaceVariables(String input, Map<String, String> variables) {
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            input = input.replace(entry.getKey(), entry.getValue());
        }
        return input;
    }

    private void addCustomJvmArgs() {
        if (Rutas.MAX_RAM != null && !Rutas.MAX_RAM.isBlank()) {
            finalArgumentToStart.add(String.format("-Xmx%s", Rutas.MAX_RAM));
        }
        String customArg = Rutas.CUSTOM_JVM_ARGS.replace("\"", "");
        List<String> customArgs = List.of(customArg.split(" "));
        if (!customArgs.isEmpty()) {
            customArgs.forEach(arg -> {
                if (arg.isEmpty() || arg.isBlank()) {
                    return;
                }
                finalArgumentToStart.add(arg);
            });
        }
    }

    private void ensureMemoryArg() {
        for (String arg : finalArgumentToStart) {
            if (arg.startsWith("-Xmx")) {
                return;
            }
        }
        finalArgumentToStart.add(1, "-Xmx2G");
    }

    private void extractNatives() {
        for (File nativeLib : version.libraryResolver.nativesLib) {
            ExtractHelper.extraerJar(nativeLib, nativePath.toFile());
        }
    }

    private void writeArgumentsFile() {
        try {
            Path file = Rutas.GAME_DIR.resolve("arguments.txt");
            Files.write(file, finalArgumentToStart);
            System.out.println("Argumentos escritos en: " + file.toAbsolutePath());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void launchProcess() {
        try {
            File gameDirFile = Rutas.GAME_DIR.toFile();
            if (!gameDirFile.exists()) {
                gameDirFile.mkdirs();
            }
            ProcessBuilder builder = new ProcessBuilder(finalArgumentToStart);
            builder.directory(gameDirFile);
            builder.inheritIO();
            int exitCode = builder.start().waitFor();
            System.out.println("El programa terminó con código: " + exitCode);
            cleanupNativesDirectory();
            registerShutdownCleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cleanupNativesDirectory() {
        File[] files = nativePath.toFile().listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            file.delete();
        }
    }

    private void registerShutdownCleanup() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            if (!legacyVersion) {
                Path rutaClassPathFile = Path.of(jvmArguments.get("${classpath}").replace("@", ""));
                rutaClassPathFile.toFile().delete();
            }
            nativePath.toFile().delete();
        }));
    }
}
