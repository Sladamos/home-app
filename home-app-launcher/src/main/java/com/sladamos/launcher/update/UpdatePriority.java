package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.util.Optional;

public class UpdatePriority {

    public static final String CORE = "core";

    private final DismissedUpdates dismissedUpdates;

    public UpdatePriority(DismissedUpdates dismissedUpdates) {
        this.dismissedUpdates = dismissedUpdates;
    }

    public ChosenUpdate choose(UpdateCandidates candidates, boolean skipPutOff) {
        Optional<PublishedRelease> coreRelease = candidates
                .coreRelease()
                .filter(release -> !skipPutOff || !dismissedUpdates.isDismissed(CORE, release.version()));
        if (coreRelease.isPresent()) {
            return new ChosenUpdate(coreRelease, Optional.empty());
        }
        Optional<AvailableModuleUpdate> moduleUpdate = candidates.moduleUpdates().stream()
                .filter(update -> !skipPutOff || !isPutOff(update.release()))
                .findFirst();
        return new ChosenUpdate(Optional.empty(), moduleUpdate);
    }

    private boolean isPutOff(ModuleRelease release) {
        return dismissedUpdates.isDismissed(release.moduleId(), release.version());
    }
}
