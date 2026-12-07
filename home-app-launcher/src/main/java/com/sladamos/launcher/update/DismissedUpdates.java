package com.sladamos.launcher.update;

import java.util.Optional;

public class DismissedUpdates {

    private final VersionMemory versionMemory;

    public DismissedUpdates(VersionMemory versionMemory) {
        this.versionMemory = versionMemory;
    }

    public boolean isDismissed(String subject, AppVersion offeredVersion) {
        Optional<AppVersion> dismissedVersion = versionMemory.versionOf(subject);
        return dismissedVersion
                .filter(dismissed -> !offeredVersion.isNewerThan(dismissed))
                .isPresent();
    }

    public void dismiss(String subject, AppVersion offeredVersion) {
        versionMemory.remember(subject, offeredVersion);
    }
}
