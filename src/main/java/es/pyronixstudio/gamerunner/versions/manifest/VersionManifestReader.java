package es.pyronixstudio.gamerunner.versions.manifest;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.VersionJson;

import java.util.List;

public class VersionManifestReader {
    private final List<VersionManifestResolver> resolvers = List.of(
            new ModernVersionManifestResolver(),
            new LegacyVersionManifestResolver()
    );

    public void inherit(VersionJson child, VersionJson parent) {
        for (VersionManifestResolver resolver : resolvers) {
            if (resolver.supports(child)) {
                resolver.inherit(child, parent);
                return;
            }
        }
        if (child.assetIndex == null && parent != null) {
            child.assetIndex = parent.assetIndex;
        }
    }
}
