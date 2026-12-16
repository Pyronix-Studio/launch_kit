package es.pyronixstudio.launch_kit.versions.manifest;

import es.pyronixstudio.launch_kit.versions.jsonhelpers.ArgumentsJson;
import es.pyronixstudio.launch_kit.versions.jsonhelpers.VersionJson;

public class ModernVersionManifestResolver implements VersionManifestResolver {
    @Override
    public boolean supports(VersionJson versionJson) {
        return versionJson != null && versionJson.arguments != null;
    }

    @Override
    public void inherit(VersionJson child, VersionJson parent) {
        if (parent == null) {
            return;
        }
        child.assetIndex = parent.assetIndex;
        ArgumentsJson childArguments = child.arguments;
        if (childArguments == null || parent.arguments == null) {
            return;
        }
        if (parent.arguments.jvm != null) {
            childArguments.jvm.addAll(parent.arguments.jvm);
        }
        if (parent.arguments.game != null) {
            childArguments.game.addAll(parent.arguments.game);
        }
        if (childArguments.defaultUserJvm == null || childArguments.defaultUserJvm.isEmpty()) {
            childArguments.defaultUserJvm = parent.arguments.defaultUserJvm;
        }
    }
}
