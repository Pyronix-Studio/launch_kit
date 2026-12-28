package es.pyronixstudio.launch_kit.versions;

import es.pyronixstudio.launch_kit.ExtractHelper;
import es.pyronixstudio.launch_kit.Rutas;
import es.pyronixstudio.launch_kit.versions.launch.CommonLaunchFormatResolver;
import es.pyronixstudio.launch_kit.versions.launch.LaunchContext;
import es.pyronixstudio.launch_kit.versions.launch.LaunchFormatResolver;
import es.pyronixstudio.launch_kit.versions.launch.LegacyLaunchFormatResolver;
import es.pyronixstudio.launch_kit.versions.launch.ModernLaunchFormatResolver;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

public class VersionRunner {

    public static void run(Version version, String userName, String token, UUID uuid) {
        new VersionRunner(version, userName, token, uuid).run();
    }

    private final LaunchContext context;
    private volatile Process gameProcess;
    private final CommonLaunchFormatResolver commonResolver = new CommonLaunchFormatResolver();
    private final List<LaunchFormatResolver> formatResolvers = List.of(
            new ModernLaunchFormatResolver(),
            new LegacyLaunchFormatResolver()
    );

    private VersionRunner(Version version, String userName, String token, UUID uuid) {
        this.context = new LaunchContext(version, userName, token, uuid);
    }

    private void run() {
        registerShutdownCleanup();
        context.command.add(Rutas.JAVA_EXECUTABLE_FILE.toAbsolutePath().toString());
        addCustomJvmArgs();
        commonResolver.resolve(context);
        for (LaunchFormatResolver resolver : formatResolvers) {
            if (resolver.supports(context)) {
                resolver.resolve(context);
                break;
            }
        }
        ensureMemoryArg();
        extractNatives();

        if (context.command.isEmpty()) {
            System.err.println("Hay un error al generar los argumentos");
            System.exit(-1);
        }

        writeArgumentsFile();
        launchProcess();
    }

    private void addCustomJvmArgs() {
        if (Rutas.MAX_RAM != null && !Rutas.MAX_RAM.isBlank()) {
            context.command.add(String.format("-Xmx%s", Rutas.MAX_RAM));
        }
        String customArg = Rutas.CUSTOM_JVM_ARGS.replace("\"", "");
        List<String> customArgs = List.of(customArg.split(" "));
        if (!customArgs.isEmpty()) {
            customArgs.forEach(arg -> {
                if (arg.isEmpty() || arg.isBlank()) {
                    return;
                }
                context.command.add(arg);
            });
        }
    }

    private void ensureMemoryArg() {
        for (String arg : context.command) {
            if (arg.startsWith("-Xmx")) {
                return;
            }
        }
        context.command.add(1, "-Xmx2G");
    }

    private void extractNatives() {
        for (File nativeLib : context.version.libraryResolver.nativesLib) {
            ExtractHelper.extraerJar(nativeLib, context.nativePath.toFile());
        }
    }

    private void writeArgumentsFile() {
        try {
            Path file = Rutas.GAME_DIR.resolve("arguments.txt");
            Files.write(file, context.getCommandForArgumentsFile());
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
            ProcessBuilder builder = new ProcessBuilder(context.command);
            builder.directory(gameDirFile);
            builder.inheritIO();
            gameProcess = builder.start();
            int exitCode = gameProcess.waitFor();
            System.out.println("El programa terminó con código: " + exitCode);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            cleanupTempFiles();
        }
    }

    private void cleanupTempFiles() {
        cleanupClassPathFile();
        cleanupNativesDirectory();
    }

    private void cleanupClassPathFile() {
        String classpath = context.jvmArguments.get("${classpath}");
        if (classpath != null && classpath.startsWith("@")) {
            deleteRecursively(Path.of(classpath.substring(1)));
        }
    }

    private void cleanupNativesDirectory() {
        deleteRecursively(context.nativePath);
    }

    private void deleteRecursively(Path path) {
        try {
            if (Files.notExists(path)) {
                return;
            }
            try (Stream<Path> paths = Files.walk(path)) {
                paths.sorted(Comparator.reverseOrder()).forEach(p -> {
                    try {
                        Files.deleteIfExists(p);
                    } catch (IOException ignored) {
                    }
                });
            }
        } catch (IOException ignored) {
        }
    }

    private void registerShutdownCleanup() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Process process = gameProcess;
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            cleanupTempFiles();
            String classpath = context.jvmArguments.get("${classpath}");
            if (classpath != null && classpath.startsWith("@")) {
                Path.of(classpath.substring(1)).toFile().deleteOnExit();
            }
            context.nativePath.toFile().deleteOnExit();
        }, "pyronix-cleanup"));
    }
}
