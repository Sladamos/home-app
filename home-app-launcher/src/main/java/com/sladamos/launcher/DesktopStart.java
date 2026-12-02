package com.sladamos.launcher;

import java.net.URI;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DesktopStart {

    private static final Logger log = LoggerFactory.getLogger(DesktopStart.class);

    private final InstanceRegistry instanceRegistry;
    private final DesktopShell desktopShell;

    public DesktopStart(InstanceRegistry instanceRegistry, DesktopShell desktopShell) {
        this.instanceRegistry = instanceRegistry;
        this.desktopShell = desktopShell;
    }

    public void launch(ApplicationStarter applicationStarter) {
        boolean firstInstance = instanceRegistry.claim();
        if (!firstInstance) {
            showRunningInstance();
            return;
        }
        RunningApplication runningApplication = applicationStarter.start();
        URI address = runningApplication.address();
        instanceRegistry.announce(address);
        desktopShell.welcome(runningApplication);
    }

    private void showRunningInstance() {
        Optional<URI> runningAddress = instanceRegistry.runningAddress();
        if (runningAddress.isEmpty()) {
            log.warn("HomeApp is already starting; try again in a moment");
            return;
        }
        desktopShell.open(runningAddress.get());
    }
}
