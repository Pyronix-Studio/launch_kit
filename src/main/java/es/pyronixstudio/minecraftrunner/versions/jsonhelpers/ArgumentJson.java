package es.pyronixstudio.minecraftrunner.versions.jsonhelpers;

import java.util.List;

public class ArgumentJson {


    public String value;
    public List<String> values;
    public List<Rule> rules;

    public List<String> getAllValues() {
        if (value != null) return List.of(value);
        return values;
    }

}
