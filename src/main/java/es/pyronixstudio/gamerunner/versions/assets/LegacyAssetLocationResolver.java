package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.Rutas;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.Asset;

import java.nio.file.Path;

public class LegacyAssetLocationResolver implements AssetLocationResolver {
    @Override
    public Path resolve(Asset asset, boolean mapToResources) {
        if (!mapToResources) {
            return null;
        }
        return Rutas.LEGACY_RESOURCE_FOLDER.resolve(asset.partialUrl);
    }
}
