package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import java.util.List;
import java.util.Optional;

public record UpdateCandidates(Optional<PublishedRelease> coreRelease, List<AvailableModuleUpdate> moduleUpdates) {}
