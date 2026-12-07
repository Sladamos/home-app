package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import java.util.List;
import java.util.Optional;

public record ChosenUpdate(Optional<PublishedRelease> coreRelease, List<AvailableModuleUpdate> moduleUpdates) {

    public boolean isEmpty() {
        return coreRelease.isEmpty() && moduleUpdates.isEmpty();
    }

    public long totalBytes() {
        long coreBytes = coreRelease.map(release -> release.installer().size()).orElse(0L);
        long moduleBytes = moduleUpdates.stream()
                .mapToLong(update -> update.release().packageFile().size())
                .sum();
        return coreBytes + moduleBytes;
    }
}
