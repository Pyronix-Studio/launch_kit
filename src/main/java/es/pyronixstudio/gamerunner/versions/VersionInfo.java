package es.pyronixstudio.gamerunner.versions;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.google.gson.annotations.SerializedName;

public class VersionInfo {

    public final String id;
    @SerializedName("url")
    public final String json_url;
    @SerializedName("type")
    public final String release_type;

    private VersionInfo(String id, String jsonUrl, String releaseType) {
        this.id = id;
        this.json_url = jsonUrl != null ? jsonUrl : "";
        this.release_type = releaseType != null ? releaseType : "";
    }

    public static VersionInfo ofLocal(String id) {
        return new VersionInfo(id, "", "");
    }

    public static VersionInfo of(JsonObject jsonObject) {
        try {
            Gson gson = new Gson();
            return gson.fromJson(jsonObject, VersionInfo.class);
        } catch (JsonSyntaxException e) {
            e.printStackTrace();
            return new VersionInfo("", "", "");
        }
    }
}
