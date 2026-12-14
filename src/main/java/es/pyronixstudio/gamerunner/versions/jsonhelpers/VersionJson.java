package es.pyronixstudio.gamerunner.versions.jsonhelpers;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class VersionJson {

    public ArgumentsJson arguments;
    public String id;
    public String mainClass;
    public String inheritsFrom;
    public String type;

    @SerializedName("assetIndex")
    public AssetsIndex assetIndex;

    public List<LibraryJson> libraries;
    public Downloads downloads;
    public String minecraftArguments;
}
