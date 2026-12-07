package com.sladamos.launcher.module;

import com.sladamos.launcher.update.AppVersion;

public record ModuleDescription(String id, AppVersion version, AppVersion requiredCore, ModuleNames names) {

    public boolean worksWith(AppVersion coreVersion) {
        return coreVersion.isTestBuild() || !requiredCore.isNewerThan(coreVersion);
    }
}
