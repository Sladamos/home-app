package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.AvailableModuleUpdate;
import java.util.Optional;

public record ChosenUpdate(Optional<PublishedRelease> coreRelease, Optional<AvailableModuleUpdate> moduleUpdate) {}
