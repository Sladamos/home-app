package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.Optional;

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

    public void removeInstallersOlderThan(AppVersion runningVersion) {
        signedInstallerDownload.removeInstallersOlderThan(runningVersion);
    }

    public Optional<SavedInstaller> installerBefore(AppVersion installedVersion) {
        return signedInstallerDownload.installerBefore(installedVersion);
    }

    public Optional<Path> installerOf(AppVersion version) {
        return signedInstallerDownload.installerOf(version);
    }

    public InstallationOutcome lastInstallation() {
        return installerStart.lastInstallation();
    }

    public void startAfterThisProgramEnds(UpdateInstallers installers) {
        installerStart.startAfterThisProgramEnds(installers);
    }
}
