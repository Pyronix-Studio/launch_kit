package es.pyronixstudio.launch_kit.versions.launch;

import es.pyronixstudio.launch_kit.Rutas;

import java.util.Arrays;
import java.util.Map;

public class LegacyLaunchFormatResolver implements LaunchFormatResolver {
    @Override
    public boolean supports(LaunchContext context) {
        return context.json.minecraftArguments != null;
    }

    @Override
    public void resolve(LaunchContext context) {
        context.gameArguments.put(key("user_properties"), "{}");
        context.gameArguments.put(key("game_assets"), Rutas.LEGACY_RESOURCE_FOLDER.toAbsolutePath().toString());
        context.jvmArguments.put(key("classpath"), context.version.libraryResolver.generateLibrariesClassPathLegacy());

        context.command.add(String.format("-Djava.library.path=%s", context.jvmArguments.get(key("natives_directory"))));
        context.command.add(String.format("-Djna.tmpdir=%s", context.jvmArguments.get(key("natives_directory"))));
        context.command.add(String.format("-Dorg.lwjgl.system.SharedLibraryExtractPath=%s", context.jvmArguments.get(key("natives_directory"))));
        context.command.add(String.format("-Dio.netty.native.workdir=%s", context.jvmArguments.get(key("natives_directory"))));
        context.command.add("-cp");
        context.command.add(context.jvmArguments.get(key("classpath")));
        context.command.add(context.version.mainClass);

        String arg = replaceVariables(context.json.minecraftArguments, context.getAllGameArguments());
        context.command.addAll(Arrays.asList(arg.split(" ")));
    }

    private String replaceVariables(String input, Map<String, String> variables) {
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            input = input.replace(entry.getKey(), entry.getValue());
        }
        return input;
    }

    private String key(String name) {
        return String.format("${%s}", name);
    }
}
