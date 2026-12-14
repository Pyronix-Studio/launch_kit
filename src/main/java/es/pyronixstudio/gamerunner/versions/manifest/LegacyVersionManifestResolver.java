package es.pyronixstudio.gamerunner.versions.manifest;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.VersionJson;

public class LegacyVersionManifestResolver implements VersionManifestResolver {
    @Override
    public boolean supports(VersionJson versionJson) {
        return versionJson != null && versionJson.minecraftArguments != null && versionJson.arguments == null;
    }

    @Override
    public void inherit(VersionJson child, VersionJson parent) {
        if (parent == null) {
            return;
        }
        if (child.assetIndex == null) {
            child.assetIndex = parent.assetIndex;
        }
    }
}
