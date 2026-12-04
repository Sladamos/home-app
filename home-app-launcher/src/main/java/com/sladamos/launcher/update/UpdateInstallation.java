package com.sladamos.launcher.update;

import java.nio.file.Path;

public class UpdateInstallation {

    private final SignedInstallerDownload signedInstallerDownload;
    private final InstallerStart installerStart;

    public UpdateInstallation(SignedInstallerDownload signedInstallerDownload, InstallerStart installerStart) {
        this.signedInstallerDownload = signedInstallerDownload;
        this.installerStart = installerStart;
    }

    public Path download(ReleaseInstaller installer, DownloadProgress downloadProgress) {
        return signedInstallerDownload.download(installer, downloadProgress);
    }

    public void removeInstallersUpTo(AppVersion installedVersion) {
        signedInstallerDownload.removeInstallersUpTo(installedVersion);
    }

    public void startAfterThisProgramEnds(Path installer) {
        installerStart.startAfterThisProgramEnds(installer);
    }
}
