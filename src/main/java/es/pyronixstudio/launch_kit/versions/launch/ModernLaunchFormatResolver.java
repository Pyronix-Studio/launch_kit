package es.pyronixstudio.launch_kit.versions.launch;

import es.pyronixstudio.launch_kit.Rutas;
import es.pyronixstudio.launch_kit.versions.RuleMatcher;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.ArgumentJson;

import java.util.List;
import java.util.Map;

public class ModernLaunchFormatResolver implements LaunchFormatResolver {
    @Override
    public boolean supports(LaunchContext context) {
        return context.json.arguments != null;
    }

    @Override
    public void resolve(LaunchContext context) {
        context.jvmArguments.put(key("classpath"), String.format("@%s", context.version.libraryResolver.classPathFile(context.runtimeUUID)));
        addArguments(context, context.json.arguments.jvm, context.jvmArguments);
        addDefaultUserJvm(context);
        context.command.add(context.version.mainClass);
        addArguments(context, context.json.arguments.game, context.getAllGameArguments());
    }

    private void addArguments(LaunchContext context, List<ArgumentJson> arguments, Map<String, String> variables) {
        if (arguments == null) {
            return;
        }
        for (ArgumentJson arg : arguments) {
            if (!RuleMatcher.isAllowed(arg.rules)) {
                continue;
            }
            for (String value : arg.getAllValues()) {
                context.command.add(replaceVariables(value, variables));
            }
        }
    }

    private void addDefaultUserJvm(LaunchContext context) {
        List<ArgumentJson> arguments = context.json.arguments.defaultUserJvm;
        if (arguments == null) {
            return;
        }
        boolean userSetMemory = Rutas.MAX_RAM != null && !Rutas.MAX_RAM.isBlank();
        for (ArgumentJson arg : arguments) {
            if (!RuleMatcher.isAllowed(arg.rules)) {
                continue;
            }
            for (String value : arg.getAllValues()) {
                String resolved = replaceVariables(value, context.jvmArguments);
                if ((resolved.startsWith("-Xms") || resolved.startsWith("-Xmx")) && userSetMemory) {
                    continue;
                }
                context.command.add(resolved);
            }
        }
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
