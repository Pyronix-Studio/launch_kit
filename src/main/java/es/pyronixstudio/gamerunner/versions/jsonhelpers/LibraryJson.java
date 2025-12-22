package es.pyronixstudio.gamerunner.versions.jsonhelpers;

import com.google.gson.annotations.SerializedName;
import es.pyronixstudio.gamerunner.Rutas;

import java.util.Map;

public class LibraryJson {

    @SerializedName("name")
    public String mavenGroup;
    @SerializedName("url")
    public String mavenUrl; //Suele ser maven
    @SerializedName("sha1")
    public String mavenSha1;
    public Downloads downloads;
    public Map<String, String> natives; // os -> classifier key
    public Rule[] rules;


    /**
     * This functions is requiered because some loaders dont use vanilla json system and use maven based url libs.
     */
    public void adaptMavenToArtifact() {

        if(mavenUrl == null)
            mavenUrl = Rutas.LIBRARY_URL_MOJANG;
        if ((downloads == null || downloads.artifact == null) && mavenGroup != null) {
            String[] parts = mavenGroup.split(":");
            if (parts.length != 3) return;
            String group = parts[0];
            String artifact = parts[1];
            String version = parts[2];

            String path = group.replace('.', '/') + "/" + artifact + "/" + version + "/" + artifact + "-" + version + ".jar";
            String fullUrl = mavenUrl.endsWith("/") ? mavenUrl + path : mavenUrl + "/" + path;

            DownloadInfo di = new DownloadInfo();
            di.path = path;
            di.url = fullUrl;
            di.sha1 = mavenSha1;
            di.size = 0;
            if (downloads == null) downloads = new Downloads();
            downloads.artifact = di;
        }
    }

}
