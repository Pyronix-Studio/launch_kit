package es.pyronixstudio.launch_kit.versions.launch;

import es.pyronixstudio.launch_kit.Rutas;
import es.pyronixstudio.launch_kit.versions.Version;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.VersionJson;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class LaunchContext {
    public final Version version;
    public final VersionJson json;
    public final String username;
    public final String token;
    public final UUID uuid;
    public final UUID runtimeUUID;
    public final Path nativePath;
    public final Map<String, String> gameArguments = new HashMap<>();
    public final Map<String, String> jvmArguments = new HashMap<>();
    public final Map<String, String> secretArguments = new HashMap<>();
    public final List<String> command = new ArrayList<>();

    public LaunchContext(Version version, String username, String token, UUID uuid) {
        this.version = version;
        this.json = version.versionJson;
        this.username = username;
        this.token = token;
        this.uuid = uuid;
        this.runtimeUUID = UUID.randomUUID();
        this.nativePath = Rutas.SPECIFIC_VERSION_FOLDER.apply(json.id).resolve(String.format("natives-%s", runtimeUUID));
    }

    public void setSecretArgument(String name, String value) {
        String key = normalizeKey(name);
        if (value == null) {
            secretArguments.remove(key);
            return;
        }
        secretArguments.put(key, value);
    }

    public Map<String, String> getAllGameArguments() {
        Map<String, String> all = new HashMap<>(gameArguments);
        all.putAll(secretArguments);
        return all;
    }

    public List<String> getCommandForArgumentsFile() {
        if (secretArguments.isEmpty()) {
            return command;
        }
        List<String> sanitized = new ArrayList<>(command.size());
        for (String arg : command) {
            String value = arg;
            for (Map.Entry<String, String> secret : secretArguments.entrySet()) {
                String secretValue = secret.getValue();
                if (secretValue != null && !secretValue.isEmpty() && !"0".equals(secretValue)) {
                    value = value.replace(secretValue, "***");
                }
            }
            sanitized.add(value);
        }
        return sanitized;
    }

    private static String normalizeKey(String name) {
        if (name.startsWith("${") && name.endsWith("}")) {
            return name;
        }
        return String.format("${%s}", name);
    }
}
