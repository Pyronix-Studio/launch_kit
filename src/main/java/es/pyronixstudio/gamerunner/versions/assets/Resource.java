package es.pyronixstudio.gamerunner.versions.assets;

import es.pyronixstudio.gamerunner.DownloadHelper;
import es.pyronixstudio.gamerunner.HashUtil;
import es.pyronixstudio.gamerunner.Rutas;
import es.pyronixstudio.gamerunner.versions.jsonhelpers.Asset;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

public class Resource {

    private static final List<AssetLocationResolver> LOCATION_RESOLVERS = List.of(
            new LegacyAssetLocationResolver(),
            new DefaultAssetLocationResolver()
    );

    public static Resource of(Asset asset) {
        return new Resource(asset);
    }

    private final Asset asset;

    public Resource(Asset asset) {
        this.asset = asset;
    }

    public void check(boolean old) {
        Path path = resolvePath(old);
        if (path == null) {
            return;
        }
        File fichero = path.toFile();
        if (!fichero.exists() || !HashUtil.sha1(fichero).equals(asset.hash)) {
            fichero.getParentFile().mkdirs();
            DownloadHelper.download(Rutas.URL_RESOURCES.apply(asset.hash), path, asset.partialUrl);
        }
    }

    private Path resolvePath(boolean mapToResources) {
        for (AssetLocationResolver resolver : LOCATION_RESOLVERS) {
            Path path = resolver.resolve(asset, mapToResources);
            if (path != null) {
                return path;
            }
        }
        return null;
    }
}
