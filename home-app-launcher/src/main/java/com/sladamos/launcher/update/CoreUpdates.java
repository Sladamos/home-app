package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CoreUpdates {

    private static final Logger log = LoggerFactory.getLogger(CoreUpdates.class);

    private final UpdateCheck updateCheck;
    private final UpdateInstallation updateInstallation;
    private final ForegroundHandover foregroundHandover = new ForegroundHandover();

    public CoreUpdates(UpdateCheck updateCheck, UpdateInstallation updateInstallation) {
        this.updateCheck = updateCheck;
        this.updateInstallation = updateInstallation;
    }

    public AppVersion installedVersion() {
        return updateCheck.installedVersion();
    }

    public Optional<PublishedRelease> newerRelease() {
        return updateCheck.newerRelease();
    }

    public void keepOnlyTheRunningInstaller() {
        AppVersion installedVersion = updateCheck.installedVersion();
        updateInstallation.removeInstallersOtherThan(installedVersion);
    }

    public InstallationOutcome lastInstallation() {
        return updateInstallation.lastInstallation();
    }

    public Optional<AppVersion> rollbackVersion() {
        AppVersion installedVersion = updateCheck.installedVersion();
        return updateInstallation.installerBefore(installedVersion).map(SavedInstaller::version);
    }

    public void rollBack() {
        AppVersion installedVersion = updateCheck.installedVersion();
        Optional<SavedInstaller> previous = updateInstallation.installerBefore(installedVersion);
        SavedInstaller installer =
                previous.orElseThrow(() -> new UpdateFailedException("No installer of an earlier HomeApp is kept"));
        foregroundHandover.allowNextProgramToComeToFront();
        Optional<Path> kept = updateInstallation.installerOf(installedVersion);
        UpdateInstallers installers = new UpdateInstallers(installer.file(), kept);
        updateInstallation.startAfterThisProgramEnds(installers);
        log.info(
                "Going back to HomeApp {} after a failed start",
                installer.version().text());
    }

    public Path download(PublishedRelease release, DownloadProgress downloadProgress) {
        return updateInstallation.download(release.installer(), downloadProgress);
    }

    public void installAfterThisProgramEnds(Path installer) {
        AppVersion installedVersion = updateCheck.installedVersion();
        Optional<Path> kept = updateInstallation.installerOf(installedVersion);
        UpdateInstallers installers = new UpdateInstallers(installer, kept);
        foregroundHandover.allowNextProgramToComeToFront();
        updateInstallation.startAfterThisProgramEnds(installers);
    }
}
