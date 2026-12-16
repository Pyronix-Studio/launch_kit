package es.pyronixstudio.launch_kit.versions.manifest;

import es.pyronixstudio.launch_kit.versions.jsonhelpers.VersionJson;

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
