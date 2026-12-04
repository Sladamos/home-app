package com.sladamos.launcher.update;

import java.nio.file.Path;

public class UpdateInstallation {

    private final InstallerDownload installerDownload;
    private final InstallerStart installerStart;

    public UpdateInstallation(InstallerDownload installerDownload, InstallerStart installerStart) {
        this.installerDownload = installerDownload;
        this.installerStart = installerStart;
    }

    public Path download(ReleaseInstaller installer, DownloadProgress downloadProgress) {
        return installerDownload.download(installer, downloadProgress);
    }

    public void startAfterThisProgramEnds(Path installer) {
        installerStart.startAfterThisProgramEnds(installer);
    }
}
