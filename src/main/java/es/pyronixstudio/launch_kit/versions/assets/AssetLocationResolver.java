package es.pyronixstudio.launch_kit.versions.assets;

import es.pyronixstudio.launch_kit.versions.jsonhelpers.Asset;

import java.nio.file.Path;

public interface AssetLocationResolver {
    Path resolve(Asset asset, boolean mapToResources);
}
