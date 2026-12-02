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
        desktopShell.starting();
        boolean firstInstance = instanceRegistry.claim();
        if (!firstInstance) {
            showRunningInstance();
            return;
        }
        RunningApplication runningApplication = start(applicationStarter);
        URI address = runningApplication.address();
        instanceRegistry.announce(address);
        desktopShell.welcome(runningApplication);
    }

    private RunningApplication start(ApplicationStarter applicationStarter) {
        try {
            return applicationStarter.start();
        } catch (RuntimeException exception) {
            desktopShell.startFailed();
            throw exception;
        }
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
