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
}
