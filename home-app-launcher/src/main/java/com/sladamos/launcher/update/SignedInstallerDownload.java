package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

public class SignedInstallerDownload {

    private final InstallerDownload installerDownload;
    private final InstallerSignature installerSignature;

    public SignedInstallerDownload(InstallerDownload installerDownload, InstallerSignature installerSignature) {
        this.installerDownload = installerDownload;
        this.installerSignature = installerSignature;
    }

    public Path download(ReleaseInstaller installer, DownloadProgress downloadProgress) {
        Path downloaded = installerDownload.download(installer, downloadProgress);
        try {
            installerSignature.verify(downloaded);
            installerDownload.keepNewestInstallers();
            return downloaded;
        } catch (UpdateFailedException exception) {
            deleteRejected(downloaded);
            throw exception;
        }
    }

    public void keepNewestInstallers() {
        installerDownload.keepNewestInstallers();
    }

    public Optional<SavedInstaller> installerBefore(AppVersion installedVersion) {
        return installerDownload.installerBefore(installedVersion);
    }

    public Optional<Path> installerOf(AppVersion version) {
        return installerDownload.installerOf(version);
    }

    private void deleteRejected(Path downloaded) {
        try {
            Files.deleteIfExists(downloaded);
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not delete the rejected installer " + downloaded, exception);
        }
    }
}
