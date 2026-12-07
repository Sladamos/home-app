package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.CancellableProgress;
import com.sladamos.launcher.update.ChangedPercent;
import com.sladamos.launcher.update.DownloadCancelledException;
import com.sladamos.launcher.update.DownloadProgress;
import com.sladamos.launcher.update.ModuleChoices;
import com.sladamos.launcher.update.UpdateFailedException;
import com.sladamos.launcher.update.UpdateWindow;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleUpdates {

    private static final Logger log = LoggerFactory.getLogger(ModuleUpdates.class);

    private final ModuleUpdateCheck moduleUpdateCheck;
    private final ModuleInstallation moduleInstallation;

    public ModuleUpdates(ModuleUpdateCheck moduleUpdateCheck, ModuleInstallation moduleInstallation) {
        this.moduleUpdateCheck = moduleUpdateCheck;
        this.moduleInstallation = moduleInstallation;
    }

    public List<AvailableModuleUpdate> newerReleases() {
        return moduleUpdateCheck.newerReleases();
    }

    public void offer(ModuleOffer moduleOffer) {
        UpdateWindow updateWindow = new UpdateWindow();
        updateWindow.offerModule(moduleOffer.view(), new WindowChoices(updateWindow, moduleOffer));
    }

    private void install(UpdateWindow updateWindow, ModuleOffer moduleOffer) {
        DownloadProgress windowProgress =
                percent -> SwingUtilities.invokeLater(() -> updateWindow.downloading(percent));
        CancellableProgress cancellableProgress = new CancellableProgress(new ChangedPercent(windowProgress));
        updateWindow.startDownload(cancellableProgress::cancel);
        Thread.ofVirtual().name("module-update").start(() -> {
            try {
                ModulePackage installed = moduleInstallation.install(moduleOffer.update(), cancellableProgress);
                log.info(
                        "Installed the module {} {}",
                        installed.id(),
                        installed.version().text());
                if (cancellableProgress.cancelled()) {
                    return;
                }
                SwingUtilities.invokeLater(() ->
                        updateWindow.moduleReady(moduleOffer.view(), () -> restartNow(updateWindow, moduleOffer)));
            } catch (DownloadCancelledException exception) {
                log.info("The module download was cancelled: {}", exception.getMessage());
            } catch (UpdateFailedException exception) {
                log.warn(
                        "Could not update the module {}",
                        moduleOffer.update().installed().id(),
                        exception);
                SwingUtilities.invokeLater(updateWindow::failed);
            }
        });
    }

    private void restartNow(UpdateWindow updateWindow, ModuleOffer moduleOffer) {
        updateWindow.restarting();
        Thread.ofVirtual().name("module-restart").start(() -> {
            try {
                moduleOffer.replies().restartNow().run();
            } catch (UpdateFailedException exception) {
                log.warn("Could not start HomeApp again", exception);
                SwingUtilities.invokeLater(updateWindow::failed);
            }
        });
    }

    private class WindowChoices implements ModuleChoices {

        private final UpdateWindow updateWindow;
        private final ModuleOffer moduleOffer;
        private final AtomicBoolean installing = new AtomicBoolean();

        private WindowChoices(UpdateWindow updateWindow, ModuleOffer moduleOffer) {
            this.updateWindow = updateWindow;
            this.moduleOffer = moduleOffer;
        }

        @Override
        public void install() {
            if (installing.compareAndSet(false, true)) {
                ModuleUpdates.this.install(updateWindow, moduleOffer);
            }
        }

        @Override
        public void later() {
            moduleOffer.replies().later().run();
        }
    }
}
