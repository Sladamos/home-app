package com.sladamos.launcher.update;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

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
            return downloaded;
        } catch (UpdateFailedException exception) {
            deleteRejected(downloaded);
            throw exception;
        }
    }

    public void removeInstallersUpTo(AppVersion installedVersion) {
        installerDownload.removeInstallersUpTo(installedVersion);
    }

    private void deleteRejected(Path downloaded) {
        try {
            Files.deleteIfExists(downloaded);
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not delete the rejected installer " + downloaded, exception);
        }
    }
}
