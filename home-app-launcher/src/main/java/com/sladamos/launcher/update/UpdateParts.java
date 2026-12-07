package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.ModuleRollback;
import com.sladamos.launcher.update.module.ModuleUpdates;
import com.sladamos.launcher.update.module.ModuleVersions;

public record UpdateParts(
        CoreUpdates coreUpdates,
        ModuleUpdates moduleUpdates,
        ModuleVersions moduleVersions,
        ModuleRollback moduleRollback,
        ApplicationRestart applicationRestart) {}
