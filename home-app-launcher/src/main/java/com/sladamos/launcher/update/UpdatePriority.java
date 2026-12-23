package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.util.List;
import java.util.Optional;

public class UpdatePriority {

    public static final String CORE = "core";

    private final DismissedUpdates dismissedUpdates;
    private final ReleaseWave releaseWave;

    public UpdatePriority(DismissedUpdates dismissedUpdates, ReleaseWave releaseWave) {
        this.dismissedUpdates = dismissedUpdates;
        this.releaseWave = releaseWave;
    }

    public ChosenUpdate choose(UpdateCandidates candidates, boolean automatic) {
        Optional<PublishedRelease> coreRelease = candidates
                .coreRelease()
                .filter(release -> !automatic || !dismissedUpdates.isDismissed(CORE, release.version()))
                .filter(release -> !automatic || releaseWave.isRipe(release.published()));
        List<AvailableModuleUpdate> moduleUpdates = candidates.moduleUpdates().stream()
                .filter(update -> !automatic || !isPutOff(update.release()))
                .filter(update ->
                        !automatic || releaseWave.isRipe(update.release().published()))
                .toList();
        return new ChosenUpdate(coreRelease, moduleUpdates);
    }

    private boolean isPutOff(ModuleRelease release) {
        return dismissedUpdates.isDismissed(release.moduleId(), release.version());
    }
}
