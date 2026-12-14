package es.pyronixstudio.gamerunner.versions;

import es.pyronixstudio.gamerunner.ExtractHelper;
import es.pyronixstudio.gamerunner.Rutas;
import es.pyronixstudio.gamerunner.versions.launch.CommonLaunchFormatResolver;
import es.pyronixstudio.gamerunner.versions.launch.LaunchContext;
import es.pyronixstudio.gamerunner.versions.launch.LaunchFormatResolver;
import es.pyronixstudio.gamerunner.versions.launch.LegacyLaunchFormatResolver;
import es.pyronixstudio.gamerunner.versions.launch.ModernLaunchFormatResolver;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public class VersionRunner {

    public static void run(Version version, String userName, String token, UUID uuid) {
        new VersionRunner(version, userName, token, uuid).run();
    }

    private final LaunchContext context;
    private final CommonLaunchFormatResolver commonResolver = new CommonLaunchFormatResolver();
    private final List<LaunchFormatResolver> formatResolvers = List.of(
            new ModernLaunchFormatResolver(),
            new LegacyLaunchFormatResolver()
    );

    private VersionRunner(Version version, String userName, String token, UUID uuid) {
        this.context = new LaunchContext(version, userName, token, uuid);
    }

    private void run() {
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
            Files.write(file, context.command);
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
            int exitCode = builder.start().waitFor();
            System.out.println("El programa terminó con código: " + exitCode);
            cleanupNativesDirectory();
            registerShutdownCleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void cleanupNativesDirectory() {
        File[] files = context.nativePath.toFile().listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            file.delete();
        }
    }

    private void registerShutdownCleanup() {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            String classpath = context.jvmArguments.get("${classpath}");
            if (classpath != null && classpath.startsWith("@")) {
                Path rutaClassPathFile = Path.of(classpath.substring(1));
                rutaClassPathFile.toFile().delete();
            }
            context.nativePath.toFile().delete();
        }));
    }
}
