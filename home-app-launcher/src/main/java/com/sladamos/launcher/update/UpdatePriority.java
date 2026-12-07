package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.util.List;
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
        List<AvailableModuleUpdate> moduleUpdates = candidates.moduleUpdates().stream()
                .filter(update -> !skipPutOff || !isPutOff(update.release()))
                .toList();
        return new ChosenUpdate(coreRelease, moduleUpdates);
    }

    private boolean isPutOff(ModuleRelease release) {
        return dismissedUpdates.isDismissed(release.moduleId(), release.version());
    }
}
