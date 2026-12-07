package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.DownloadProgress;
import java.util.List;

public class ModuleUpdates {

    private final ModuleUpdateCheck moduleUpdateCheck;
    private final ModuleInstallation moduleInstallation;

    public ModuleUpdates(ModuleUpdateCheck moduleUpdateCheck, ModuleInstallation moduleInstallation) {
        this.moduleUpdateCheck = moduleUpdateCheck;
        this.moduleInstallation = moduleInstallation;
    }

    public List<AvailableModuleUpdate> newerReleases() {
        return moduleUpdateCheck.newerReleases();
    }

    public ModulePackage install(AvailableModuleUpdate update, DownloadProgress downloadProgress) {
        return moduleInstallation.install(update, downloadProgress);
    }
}
