package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.Asset;

import java.nio.file.Path;

public interface AssetLocationResolver {
    Path resolve(Asset asset, boolean mapToResources);
}
