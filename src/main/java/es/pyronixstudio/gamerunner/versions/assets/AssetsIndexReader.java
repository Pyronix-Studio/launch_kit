package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.AssetsJsonIndex;

import java.util.List;
import java.util.Map;

public class AssetsIndexReader {
    private final List<AssetsIndexParser> parsers = List.of(
            new ObjectsAssetsIndexParser()
    );

    public AssetsJsonIndex read(Map<String, Object> root) {
        for (AssetsIndexParser parser : parsers) {
            AssetsJsonIndex index = parser.parse(root);
            if (index != null) {
                return index;
            }
        }
        return null;
    }
}
