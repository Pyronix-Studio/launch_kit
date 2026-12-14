package es.pyronixstudio.gamerunner;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.gamerunner.microsoft.MinecraftSession;
import es.pyronixstudio.gamerunner.versions.Version;
import es.pyronixstudio.gamerunner.versions.VersionInfo;
import es.pyronixstudio.gamerunner.versions.VersionRunner;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

public class MinecraftVersionsManager {

    public static final Map<String, VersionInfo> VERSIONES = new HashMap<>();
    public static final Map<String, VersionInfo> versiones = VERSIONES;

    public void init(MinecraftSession session) {
        cargarVersionesRemotas();
        cargarVersionesLocales();
        if (Rutas.MINECRAFT_VERSION != null) {
            iniciarVersionSeleccionada(session);
            return;
        }
        iniciarGui();
    }

    private void cargarVersionesLocales() {
        File versionsFolder = Rutas.VERSIONS_FOLDER.toFile();
        if (!versionsFolder.exists()) {
            return;
        }
        File[] children = versionsFolder.listFiles();
        if (children == null) {
            return;
        }
        for (File versionDir : children) {
            if (versionDir.isDirectory()) {
                String versionId = versionDir.getName();
                VERSIONES.putIfAbsent(versionId, VersionInfo.ofLocal(versionId));
            }
        }
    }

    private void cargarVersionesRemotas() {
        try {
            EasyHttpRequest request = EasyHttpRequest.newBuilder().url(Rutas.VERSION_MANIFEST_URL).build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonArray versions = json.getAsJsonArray("versions");
            for (int i = 0; i < versions.size(); i++) {
                JsonObject version = versions.get(i).getAsJsonObject();
                String id = version.get("id").getAsString();
                VERSIONES.put(id, VersionInfo.of(version));
            }
        } catch (Exception e) {
            System.err.println("No se a podido cargar las versiones remotas, parece que no hay conexion a internet");
        }
    }

    private void iniciarVersionSeleccionada(MinecraftSession session) {
        VersionInfo elegida = VERSIONES.get(Rutas.MINECRAFT_VERSION);
        Version version = Version.of(elegida);
        if (version.checkAssetsAndLibsIntegrity()) {
            if (session != null) {
                VersionRunner.run(version, session.username, session.accessToken, session.uuid);
            } else {
                VersionRunner.run(version, Rutas.PLAYER_NAME, null, null);
            }
        }
    }

    private void iniciarGui() {
    }
}
