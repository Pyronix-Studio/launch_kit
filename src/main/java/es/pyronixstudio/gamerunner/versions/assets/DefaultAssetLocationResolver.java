package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.Rutas;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.Asset;

import java.nio.file.Path;

public class DefaultAssetLocationResolver implements AssetLocationResolver {
    @Override
    public Path resolve(Asset asset, boolean mapToResources) {
        return Rutas.ASSET_FILE.apply(asset.hash);
    }
}
