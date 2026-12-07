package com.sladamos.launcher.update;

import com.sladamos.launcher.RunningApplication;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CombinedUpdates {

    private static final Logger log = LoggerFactory.getLogger(CombinedUpdates.class);

    private final UpdateParts updateParts;

    public CombinedUpdates(UpdateParts updateParts) {
        this.updateParts = updateParts;
    }

    public void offer(UpdateBundle updateBundle, RunningApplication runningApplication) {
        UpdateWindow updateWindow = new UpdateWindow();
        OfferedBundle offeredBundle = new OfferedBundle(updateBundle, runningApplication);
        updateWindow.offerBundle(updateBundle.view(), new WindowChoices(updateWindow, offeredBundle));
    }

    private void install(UpdateWindow updateWindow, OfferedBundle offeredBundle) {
        DownloadProgress windowProgress =
                percent -> SwingUtilities.invokeLater(() -> updateWindow.downloading(percent));
        CancellableProgress cancellableProgress = new CancellableProgress(new ChangedPercent(windowProgress));
        ChosenUpdate chosen = offeredBundle.updateBundle().chosen();
        BundleProgress bundleProgress = new BundleProgress(cancellableProgress, chosen.totalBytes());
        log.info("Installing the update");
        updateWindow.startDownload(() -> {
            log.info("The update download was cancelled by the user");
            cancellableProgress.cancel();
        });
        Thread.ofVirtual().name("update-download").start(() -> {
            try {
                installModules(chosen, bundleProgress);
                Optional<Path> installer = downloadedCore(chosen, bundleProgress);
                if (cancellableProgress.cancelled()) {
                    return;
                }
                DownloadedBundle downloadedBundle = new DownloadedBundle(installer, offeredBundle);
                SwingUtilities.invokeLater(
                        () -> updateWindow.bundleReady(() -> installNow(updateWindow, downloadedBundle)));
            } catch (DownloadCancelledException exception) {
                log.info("The update download was cancelled: {}", exception.getMessage());
            } catch (UpdateFailedException exception) {
                log.warn("Could not download the update", exception);
                SwingUtilities.invokeLater(updateWindow::failed);
            }
        });
    }

    private void installModules(ChosenUpdate chosen, BundleProgress bundleProgress) {
        for (AvailableModuleUpdate moduleUpdate : chosen.moduleUpdates()) {
            long packageBytes = moduleUpdate.release().packageFile().size();
            DownloadProgress moduleProgress = bundleProgress.nextPart(packageBytes);
            ModulePackage installed = updateParts.moduleUpdates().install(moduleUpdate, moduleProgress);
            log.info(
                    "Installed the module {} {}",
                    installed.id(),
                    installed.version().text());
        }
    }

    private Optional<Path> downloadedCore(ChosenUpdate chosen, BundleProgress bundleProgress) {
        if (chosen.coreRelease().isEmpty()) {
            return Optional.empty();
        }
        PublishedRelease release = chosen.coreRelease().get();
        DownloadProgress coreProgress =
                bundleProgress.nextPart(release.installer().size());
        Path downloaded = updateParts.coreUpdates().download(release, coreProgress);
        return Optional.of(downloaded);
    }

    private void installNow(UpdateWindow updateWindow, DownloadedBundle downloadedBundle) {
        log.info(
                "Finishing the update: HomeApp installer {}",
                downloadedBundle.installer().isPresent());
        updateWindow.installing();
        Thread.ofVirtual().name("update-install").start(() -> {
            try {
                startAfterThisProgramEnds(downloadedBundle.installer());
                log.info("Closing HomeApp to finish the update");
                downloadedBundle.offeredBundle().runningApplication().close();
            } catch (UpdateFailedException exception) {
                log.warn("Could not finish the update", exception);
                SwingUtilities.invokeLater(updateWindow::failed);
            }
        });
    }

    private void startAfterThisProgramEnds(Optional<Path> installer) {
        if (installer.isPresent()) {
            updateParts.coreUpdates().installAfterThisProgramEnds(installer.get());
            return;
        }
        updateParts.applicationRestart().startAgainAfterThisProgramEnds();
    }

    private void showPage(PublishedRelease release) {
        try {
            Desktop.getDesktop().browse(release.page());
        } catch (IOException exception) {
            log.warn("Could not open {}", release.page(), exception);
        }
    }

    private record OfferedBundle(UpdateBundle updateBundle, RunningApplication runningApplication) {}

    private record DownloadedBundle(Optional<Path> installer, OfferedBundle offeredBundle) {}

    private class WindowChoices implements UpdateChoices {

        private final UpdateWindow updateWindow;
        private final OfferedBundle offeredBundle;
        private final AtomicBoolean installing = new AtomicBoolean();

        private WindowChoices(UpdateWindow updateWindow, OfferedBundle offeredBundle) {
            this.updateWindow = updateWindow;
            this.offeredBundle = offeredBundle;
        }

        @Override
        public void install() {
            if (installing.compareAndSet(false, true)) {
                CombinedUpdates.this.install(updateWindow, offeredBundle);
            }
        }

        @Override
        public void showReleasePage() {
            offeredBundle.updateBundle().chosen().coreRelease().ifPresent(CombinedUpdates.this::showPage);
        }

        @Override
        public void later() {
            offeredBundle.updateBundle().later().run();
        }
    }
}
