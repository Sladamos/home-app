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

    public void keepNewestInstallers() {
        updateInstallation.keepNewestInstallers();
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
        updateInstallation.startAfterThisProgramEnds(installer.file());
        log.info(
                "Going back to HomeApp {} after a failed start",
                installer.version().text());
    }

    public void offer(CoreOffer coreOffer, RunningApplication runningApplication) {
        UpdateWindow updateWindow = new UpdateWindow();
        PublishedRelease release = coreOffer.release();
        UpdateOfferView view = new UpdateOfferView(release, updateCheck.installedVersion(), coreOffer.notes());
        OfferedUpdate offeredUpdate = new OfferedUpdate(coreOffer, runningApplication);
        updateWindow.offer(view, new WindowChoices(updateWindow, offeredUpdate));
    }

    private void install(UpdateWindow updateWindow, OfferedUpdate offeredUpdate) {
        DownloadProgress windowProgress =
                percent -> SwingUtilities.invokeLater(() -> updateWindow.downloading(percent));
        CancellableProgress cancellableProgress = new CancellableProgress(new ChangedPercent(windowProgress));
        updateWindow.startDownload(cancellableProgress::cancel);
        Thread.ofVirtual().name("update-download").start(() -> {
            try {
                PublishedRelease release = offeredUpdate.coreOffer().release();
                Path downloaded = updateInstallation.download(release.installer(), cancellableProgress);
                if (cancellableProgress.cancelled()) {
                    return;
                }
                DownloadedUpdate downloadedUpdate = new DownloadedUpdate(downloaded, offeredUpdate);
                AppVersion version = release.version();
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
                PublishedRelease release = offeredUpdate.coreOffer().release();
                log.info(
                        "Closing HomeApp to install version {}",
                        release.version().text());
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

    private record OfferedUpdate(CoreOffer coreOffer, RunningApplication runningApplication) {}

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
                CoreUpdates.this.install(updateWindow, offeredUpdate);
            }
        }

        @Override
        public void showReleasePage() {
            showPage(offeredUpdate.coreOffer().release());
        }

        @Override
        public void later() {
            offeredUpdate.coreOffer().later().run();
        }
    }
}
