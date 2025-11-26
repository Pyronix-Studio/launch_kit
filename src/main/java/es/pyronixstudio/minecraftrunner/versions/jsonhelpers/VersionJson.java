package es.pyronixstudio.minecraftrunner.versions.jsonhelpers;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class VersionJson {

    public ArgumentsJson arguments;
    public String id;
    public String mainClass;
    public String inheritsFrom; // opcional
    public String type; // release, snapshot, etc.

    @SerializedName("assetIndex")
    public AssetsIndex assetIndex;

    public List<LibraryJson> libraries;
    public Downloads downloads;

    //SON LOS GAME ARGS PARA VERSIONES MUY ANTIGUAS
    public String minecraftArguments;

}
