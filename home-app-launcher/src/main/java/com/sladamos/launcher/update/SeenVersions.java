package com.sladamos.launcher.update;

import java.util.Optional;

public class SeenVersions {

    private final VersionMemory versionMemory;

    public SeenVersions(VersionMemory versionMemory) {
        this.versionMemory = versionMemory;
    }

    public boolean isNewSince(String subject, AppVersion currentVersion, InstallationHistory installationHistory) {
        Optional<AppVersion> seenVersion = versionMemory.versionOf(subject);
        if (seenVersion.isEmpty()) {
            return installationHistory == InstallationHistory.EARLIER;
        }
        return currentVersion.isNewerThan(seenVersion.get());
    }

    public void see(String subject, AppVersion currentVersion) {
        versionMemory.remember(subject, currentVersion);
    }
}
