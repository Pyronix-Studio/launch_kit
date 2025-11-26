package es.pyronixstudio.minecraftrunner.versions.jsonhelpers;

import com.google.gson.*;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class ArgumentJsonAdapter implements JsonDeserializer<ArgumentJson> {
    @Override
    public ArgumentJson deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        ArgumentJson arg = new ArgumentJson();

        if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            // Si es string simple
            arg.value = json.getAsString();
        } else if (json.isJsonObject()) {
            // Si es objeto con value/values/rules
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
                arg.rules = context.deserialize(obj.get("rules"), Rule[].class) != null
                        ? List.of(context.deserialize(obj.get("rules"), Rule[].class))
                        : null;
            }
        } else {
            throw new JsonParseException("Unexpected JSON type: " + json);
        }

        return arg;
    }
}
