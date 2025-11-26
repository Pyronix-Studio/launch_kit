package es.pyronixstudio.minecraftrunner.versions.jsonhelpers;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class AssetsJsonIndex {
    @SerializedName("map_to_resources")
    public boolean mapToResources;

    @SerializedName("objects")
    public List<Asset> assets;

}
