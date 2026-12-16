package es.pyronixstudio.launch_kit.versions.jsonhelpers;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class ArgumentJsonAdapter implements JsonDeserializer<ArgumentJson> {
    @Override
    public ArgumentJson deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        ArgumentJson arg = new ArgumentJson();
        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            arg.value = json.getAsString();
            return arg;
        }
        if (json.isJsonObject()) {
            JsonObject obj = json.getAsJsonObject();
            if (obj.has("value")) {
                JsonElement val = obj.get("value");
                if (val.isJsonArray()) {
                    List<String> values = new ArrayList<>();
                    for (JsonElement e : val.getAsJsonArray()) {
                        values.add(e.getAsString());
                    }
                    arg.values = values;
                } else if (val.isJsonPrimitive()) {
                    arg.value = val.getAsString();
                }
            }
            if (obj.has("rules")) {
                Rule[] rules = context.deserialize(obj.get("rules"), Rule[].class);
                arg.rules = rules != null ? List.of(rules) : null;
            }
            return arg;
        }
        throw new JsonParseException("Unexpected JSON type: " + json);
    }
}
