package es.pyronixstudio.minecraftrunner.versions;

import es.pyronixstudio.minecraftrunner.DownloadHelper;
import es.pyronixstudio.minecraftrunner.HashUtil;
import es.pyronixstudio.minecraftrunner.Rutas;
import es.pyronixstudio.minecraftrunner.versions.jsonhelpers.Asset;

import java.io.File;
import java.nio.file.Path;

public class Resource {

    public static Resource of(Asset asset){
        return new Resource(asset);
    }

    private  final Asset asset;
    public Resource(Asset asset) {
        this.asset = asset;
    }

    public void check(boolean old) {
        String originalSha1 = asset.hash;
        Path path = old ? Rutas.LEGACY_RESOURCE_FOLDER.resolve(asset.partialUrl): Rutas.ASSET_FILE.apply(originalSha1);
        File fichero = path.toFile();
        if (!fichero.exists() || !HashUtil.sha1(fichero).equals(originalSha1)) {
            fichero.getParentFile().mkdirs();
            DownloadHelper.download(Rutas.URL_RESOURCES.apply(originalSha1), path, asset.partialUrl);
        }
    }



}
