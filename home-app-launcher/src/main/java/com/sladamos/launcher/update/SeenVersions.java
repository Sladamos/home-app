package com.sladamos.launcher.update;

import java.util.Optional;

public class SeenVersions {

    private final VersionMemory versionMemory;

    public SeenVersions(VersionMemory versionMemory) {
        this.versionMemory = versionMemory;
    }

    public boolean isNewSinceLastStart(String subject, AppVersion currentVersion) {
        Optional<AppVersion> seenVersion = versionMemory.versionOf(subject);
        return seenVersion.filter(currentVersion::isNewerThan).isPresent();
    }

    public void see(String subject, AppVersion currentVersion) {
        versionMemory.remember(subject, currentVersion);
    }
}
