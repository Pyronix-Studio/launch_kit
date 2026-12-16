package es.pyronixstudio.launch_kit.versions.assets;

import es.pyronixstudio.launch_kit.versions.jsonhelpers.AssetsJsonIndex;

import java.util.Map;

public interface AssetsIndexParser {
    AssetsJsonIndex parse(Map<String, Object> root);
}
