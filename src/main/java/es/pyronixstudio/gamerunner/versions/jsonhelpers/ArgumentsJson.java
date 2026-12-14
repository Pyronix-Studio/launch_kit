package es.pyronixstudio.gamerunner.versions.jsonhelpers;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class ArgumentsJson {

    public List<ArgumentJson> game = new ArrayList<>();
    public List<ArgumentJson> jvm = new ArrayList<>();
    @SerializedName("default-user-jvm")
    public List<ArgumentJson> defaultUserJvm = new ArrayList<>();

}
