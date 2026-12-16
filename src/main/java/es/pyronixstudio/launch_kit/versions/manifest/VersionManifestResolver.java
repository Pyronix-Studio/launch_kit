package es.pyronixstudio.launch_kit.versions.manifest;

import es.pyronixstudio.launch_kit.versions.jsonhelpers.VersionJson;

public interface VersionManifestResolver {
    boolean supports(VersionJson versionJson);

    void inherit(VersionJson child, VersionJson parent);
}
