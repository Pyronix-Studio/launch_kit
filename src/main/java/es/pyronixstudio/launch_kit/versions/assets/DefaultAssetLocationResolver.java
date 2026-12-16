package es.pyronixstudio.launch_kit.versions.assets;

import es.pyronixstudio.launch_kit.Rutas;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.Asset;

import java.nio.file.Path;

public class DefaultAssetLocationResolver implements AssetLocationResolver {
    @Override
    public Path resolve(Asset asset, boolean mapToResources) {
        return Rutas.ASSET_FILE.apply(asset.hash);
    }
}
