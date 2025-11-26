package es.pyronixstudio.minecraftrunner.versions;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;
import com.google.gson.JsonSyntaxException;

public class VersionInfo {

    // Campos públicos
    public final String id;
    @SerializedName("url")
    public final String json_url;
    @SerializedName("type")
    public final String release_type;

    // Constructor privado para inicialización
    private VersionInfo(String id, String json_url, String release_type) {
        this.id = id;
        this.json_url = json_url != null ? json_url : "";
        this.release_type = release_type != null ? release_type : "";
    }

    // Crear VersionInfo local (sin JSON)
    public static VersionInfo ofLocal(String id){
        return new VersionInfo(id, "", "");
    }

    // Parsear desde JSON string
    public static VersionInfo of(JsonObject jsonObject) {
        try {
            Gson gson = new Gson();
            VersionInfo parsed = gson.fromJson(jsonObject, VersionInfo.class);
            return parsed;
        } catch (JsonSyntaxException e) {
            e.printStackTrace();
            return new VersionInfo("", "", "");
        }
    }

}
