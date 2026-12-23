package com.sladamos.launcher.update;

import java.util.Optional;

public class SeenVersions {

    private final VersionMemory versionMemory;

    public SeenVersions(VersionMemory versionMemory) {
        this.versionMemory = versionMemory;
    }

    public boolean isNewSince(SeenCandidate seenCandidate) {
        Optional<AppVersion> seenVersion = versionMemory.versionOf(seenCandidate.subject());
        if (seenVersion.isEmpty()) {
            return seenCandidate.history() == InstallationHistory.EARLIER;
        }
        return seenCandidate.version().isNewerThan(seenVersion.get());
    }

    public void see(String subject, AppVersion currentVersion) {
        versionMemory.remember(subject, currentVersion);
    }
}
