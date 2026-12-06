package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReleaseUpdates implements Updates {

    private static final Logger log = LoggerFactory.getLogger(ReleaseUpdates.class);

    private final UpdateCheck updateCheck;
    private final UpdateInstallation updateInstallation;
    private final ForegroundHandover foregroundHandover = new ForegroundHandover();

    public ReleaseUpdates(UpdateCheck updateCheck, UpdateInstallation updateInstallation) {
        this.updateCheck = updateCheck;
        this.updateInstallation = updateInstallation;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public void offerWhenNewer(RunningApplication runningApplication) {
        Thread.ofVirtual().name("update-check").start(() -> {
            try {
                updateInstallation.keepNewestInstallers();
                Optional<PublishedRelease> newerRelease = updateCheck.newerRelease();
                newerRelease.ifPresent(release -> SwingUtilities.invokeLater(() -> offer(release, runningApplication)));
            } catch (UpdateFailedException exception) {
                log.info("Could not check for a newer HomeApp: {}", exception.getMessage());
            }
        });
    }

    @Override
    public Optional<AppVersion> rollbackVersion() {
        AppVersion installedVersion = updateCheck.installedVersion();
        return updateInstallation.installerBefore(installedVersion).map(SavedInstaller::version);
    }

    @Override
    public void rollBack() {
        AppVersion installedVersion = updateCheck.installedVersion();
        Optional<SavedInstaller> previous = updateInstallation.installerBefore(installedVersion);
        SavedInstaller installer =
                previous.orElseThrow(() -> new UpdateFailedException("No installer of an earlier HomeApp is kept"));
        foregroundHandover.allowNextProgramToComeToFront();
        updateInstallation.startAfterThisProgramEnds(installer.file());
        log.info(
                "Going back to HomeApp {} after a failed start",
                installer.version().text());
    }

    @Override
    public void checkOnRequest(RunningApplication runningApplication, UpdateNotice updateNotice) {
        Thread.ofVirtual().name("update-check").start(() -> {
            try {
                Optional<PublishedRelease> newerRelease = updateCheck.newerRelease();
                AppVersion installedVersion = updateCheck.installedVersion();
                SwingUtilities.invokeLater(() -> newerRelease.ifPresentOrElse(
                        release -> offer(release, runningApplication), () -> updateNotice.upToDate(installedVersion)));
            } catch (UpdateFailedException exception) {
                log.warn("Could not check for a newer HomeApp: {}", exception.getMessage());
                SwingUtilities.invokeLater(updateNotice::checkFailed);
            }
        });
    }

    private void offer(PublishedRelease release, RunningApplication runningApplication) {
        UpdateWindow updateWindow = new UpdateWindow();
        UpdateOfferView view = new UpdateOfferView(release, updateCheck.installedVersion());
        OfferedUpdate offeredUpdate = new OfferedUpdate(release, runningApplication);
        updateWindow.offer(view, new WindowChoices(updateWindow, offeredUpdate));
    }

    private void install(UpdateWindow updateWindow, OfferedUpdate offeredUpdate) {
        DownloadProgress windowProgress =
                percent -> SwingUtilities.invokeLater(() -> updateWindow.downloading(percent));
        CancellableProgress cancellableProgress = new CancellableProgress(new ChangedPercent(windowProgress));
        updateWindow.startDownload(cancellableProgress::cancel);
        Thread.ofVirtual().name("update-download").start(() -> {
            try {
                ReleaseInstaller installer = offeredUpdate.release().installer();
                Path downloaded = updateInstallation.download(installer, cancellableProgress);
                if (cancellableProgress.cancelled()) {
                    return;
                }
                DownloadedUpdate downloadedUpdate = new DownloadedUpdate(downloaded, offeredUpdate);
                AppVersion version = offeredUpdate.release().version();
                SwingUtilities.invokeLater(
                        () -> updateWindow.ready(version, () -> installNow(updateWindow, downloadedUpdate)));
            } catch (DownloadCancelledException exception) {
                log.info("The update download was cancelled: {}", exception.getMessage());
            } catch (UpdateFailedException exception) {
                log.warn("Could not download the newer HomeApp", exception);
                SwingUtilities.invokeLater(updateWindow::failed);
            }
        });
    }

    private void installNow(UpdateWindow updateWindow, DownloadedUpdate downloadedUpdate) {
        updateWindow.installing();
        foregroundHandover.allowNextProgramToComeToFront();
        Thread.ofVirtual().name("update-install").start(() -> {
            try {
                updateInstallation.startAfterThisProgramEnds(downloadedUpdate.installer());
                OfferedUpdate offeredUpdate = downloadedUpdate.offeredUpdate();
                log.info(
                        "Closing HomeApp to install version {}",
                        offeredUpdate.release().version().text());
                offeredUpdate.runningApplication().close();
            } catch (UpdateFailedException exception) {
                log.warn("Could not start the installer of the newer HomeApp", exception);
                SwingUtilities.invokeLater(updateWindow::failed);
            }
        });
    }

    private void showPage(PublishedRelease release) {
        try {
            Desktop.getDesktop().browse(release.page());
        } catch (IOException exception) {
            log.warn("Could not open {}", release.page(), exception);
        }
    }

    private record OfferedUpdate(PublishedRelease release, RunningApplication runningApplication) {}

    private record DownloadedUpdate(Path installer, OfferedUpdate offeredUpdate) {}

    private class WindowChoices implements UpdateChoices {

        private final UpdateWindow updateWindow;
        private final OfferedUpdate offeredUpdate;
        private final AtomicBoolean installing = new AtomicBoolean();

        private WindowChoices(UpdateWindow updateWindow, OfferedUpdate offeredUpdate) {
            this.updateWindow = updateWindow;
            this.offeredUpdate = offeredUpdate;
        }

        @Override
        public void install() {
            if (installing.compareAndSet(false, true)) {
                ReleaseUpdates.this.install(updateWindow, offeredUpdate);
            }
        }

        @Override
        public void showReleasePage() {
            showPage(offeredUpdate.release());
        }
    }
}
