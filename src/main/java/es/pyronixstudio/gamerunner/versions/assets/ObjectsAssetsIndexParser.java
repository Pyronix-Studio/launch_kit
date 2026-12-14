package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.Asset;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.AssetsJsonIndex;

import java.util.ArrayList;
import java.util.Map;

public class ObjectsAssetsIndexParser implements AssetsIndexParser {
    @Override
    public AssetsJsonIndex parse(Map<String, Object> root) {
        Object objectsValue = root.get("objects");
        if (!(objectsValue instanceof Map)) {
            return null;
        }
        Map<String, Object> objects = (Map<String, Object>) objectsValue;
        AssetsJsonIndex index = new AssetsJsonIndex();
        index.assets = new ArrayList<>();
        Object mapToResources = root.get("map_to_resources");
        index.mapToResources = mapToResources instanceof Boolean && (Boolean) mapToResources;
        for (Map.Entry<String, Object> entry : objects.entrySet()) {
            Object value = entry.getValue();
            if (!(value instanceof Map)) {
                continue;
            }
            Map<String, Object> data = (Map<String, Object>) value;
            Object hash = data.get("hash");
            if (!(hash instanceof String)) {
                continue;
            }
            Asset asset = new Asset();
            asset.partialUrl = entry.getKey();
            asset.hash = (String) hash;
            index.assets.add(asset);
        }
        return index;
    }
}
