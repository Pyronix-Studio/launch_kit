package es.pyronixstudio.minecraftrunner.versions.jsonhelpers;

import java.util.Map;

public class LibraryJson {

    public String name;
    public Downloads downloads;
    public Map<String, String> natives; // os -> classifier key
    public Rule[] rules;
}
