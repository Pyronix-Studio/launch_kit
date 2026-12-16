package es.pyronixstudio.launch_kit.versions.launch;

import es.pyronixstudio.launch_kit.Rutas;

import java.io.File;

public class CommonLaunchFormatResolver implements LaunchFormatResolver {
    @Override
    public boolean supports(LaunchContext context) {
        return true;
    }

    @Override
    public void resolve(LaunchContext context) {
        context.jvmArguments.put(key("natives_directory"), context.nativePath.toAbsolutePath().toString());
        context.jvmArguments.put(key("launcher_name"), "PyronixLauncher");
        context.jvmArguments.put(key("launcher_version"), "21");
        context.jvmArguments.put(key("library_directory"), Rutas.LIBRARY_DIR.toAbsolutePath().toString());
        if (context.version.hasParent()) {
            context.jvmArguments.put(key("version_name"), context.version.inheritsFrom.versionJson.id);
        }
        context.jvmArguments.put(key("classpath_separator"), File.pathSeparator);

        context.gameArguments.put(key("auth_player_name"), context.username);
        context.gameArguments.put(key("version_name"), context.json.id);
        context.gameArguments.put(key("game_directory"), Rutas.GAME_DIR.toAbsolutePath().toString());
        context.gameArguments.put(key("assets_root"), Rutas.ASSETS_FOLDER.toAbsolutePath().toString());
        if (context.json.assetIndex != null) {
            context.gameArguments.put(key("assets_index_name"), context.json.assetIndex.id);
        }
        context.gameArguments.put(key("auth_uuid"), context.uuid.toString());
        context.gameArguments.put(key("auth_access_token"), context.token == null ? "0" : context.token);
        context.gameArguments.put(key("auth_session"), context.token == null ? "0" : context.token);
        context.gameArguments.put(key("clientid"), Rutas.CLIENT_ID);
        context.gameArguments.put(key("auth_xuid"), "0");
        context.gameArguments.put(key("user_type"), context.token == null ? "offline" : "msa");
        context.gameArguments.put(key("version_type"), context.json.type);
    }

    private String key(String name) {
        return String.format("${%s}", name);
    }
}
