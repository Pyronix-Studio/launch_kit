package es.pyronixstudio.minecraftrunner;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.joel.EasyBodyHandler;
import com.joel.EasyHttpRequest;
import com.joel.EasyHttpResponse;
import es.pyronixstudio.minecraftrunner.versions.Version;
import es.pyronixstudio.minecraftrunner.versions.VersionInfo;
import es.pyronixstudio.minecraftrunner.versions.VersionRunner;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class MinecraftVersionsManager {

    public static final Map<String, VersionInfo> versiones = new HashMap<>();

    public void init(){
        agregarVersionesRemotas();
        agregarVersionesLocales();
        if(Rutas.MINECRAFT_VERSION != null){
            procesar();
            return;
        }
        inciciarGui();

    }

    private void agregarVersionesLocales() {
        File versionsFolder = new File(Rutas.VERSIONS_FOLDER.toAbsolutePath().toString());
        if (!versionsFolder.exists()) return;

        for (File versionDir : versionsFolder.listFiles()) {
            if (versionDir.isDirectory()) {
                String versionId = versionDir.getName();
                versiones.putIfAbsent(versionId, VersionInfo.ofLocal(versionId));
            }
        }
    }

    private void agregarVersionesRemotas(){
        try {
            EasyHttpRequest request = EasyHttpRequest.newBuilder().url(Rutas.VERSION_MANIFEST_URL).build();
            EasyHttpResponse<String> response = MinecraftLaunch.client.send(request, EasyBodyHandler.ofString());

            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonArray versions = json.getAsJsonArray("versions");
            for (int i = 0; i < versions.size(); i++) {
                JsonObject version = versions.get(i).getAsJsonObject();
                String id = version.get("id").getAsString();
                versiones.put(id, VersionInfo.of(version));
            }
        }catch (Exception e){
           System.err.println("No se a podido cargar las versiones remotas, parece que no hay conexion a internet");
        }
    }

    private void procesar(){
        VersionInfo elegida = versiones.get(Rutas.MINECRAFT_VERSION);
        checkCompability(elegida);
        Version version = Version.of(elegida);
        if(version.checkAssetsAndLibsIntegrity()){
            VersionRunner.run(version, Rutas.PLAYER_NAME, null, null);
        }
    }

    private void checkCompability(VersionInfo version){
        if(version.id.contains("fabric")){
            System.err.println("Este lanzador aun no soporta fabric ya soporta Vanilla,Forge,Neoforge");
            System.exit(-1);
        }
    }


    private void inciciarGui(){

    }

}
