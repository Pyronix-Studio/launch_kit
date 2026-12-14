package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.AssetsJsonIndex;

import java.util.Map;

public interface AssetsIndexParser {
    AssetsJsonIndex parse(Map<String, Object> root);
}
