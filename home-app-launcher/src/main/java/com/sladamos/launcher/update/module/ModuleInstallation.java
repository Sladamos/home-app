package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.DownloadProgress;
import java.nio.file.Path;
import java.util.List;

public class ModuleInstallation {

    private final ModuleDownload moduleDownload;
    private final ModuleUnpacking moduleUnpacking;

    public ModuleInstallation(ModuleDownload moduleDownload, ModuleUnpacking moduleUnpacking) {
        this.moduleDownload = moduleDownload;
        this.moduleUnpacking = moduleUnpacking;
    }

    public ModulePackage installFirst(ModuleRelease release, DownloadProgress downloadProgress) {
        Path downloaded = moduleDownload.download(release, downloadProgress);
        try {
            return moduleUnpacking.unpack(downloaded, release);
        } finally {
            moduleDownload.remove(downloaded);
        }
    }

    public ModulePackage install(AvailableModuleUpdate update, DownloadProgress downloadProgress) {
        ModuleRelease release = update.release();
        Path downloaded = moduleDownload.download(release, downloadProgress);
        try {
            ModulePackage installed = moduleUnpacking.unpack(downloaded, release);
            Path previousFolder = update.installed().folder();
            moduleUnpacking.keepOnly(release.moduleId(), List.of(installed.folder(), previousFolder));
            return installed;
        } finally {
            moduleDownload.remove(downloaded);
        }
    }
}
