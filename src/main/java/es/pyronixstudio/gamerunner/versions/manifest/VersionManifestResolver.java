package es.pyronixstudio.gamerunner.versions.manifest;

import es.pyronixstudio.gamerunner.versions.jsonhelpers.VersionJson;

public interface VersionManifestResolver {
    boolean supports(VersionJson versionJson);

    void inherit(VersionJson child, VersionJson parent);
}
