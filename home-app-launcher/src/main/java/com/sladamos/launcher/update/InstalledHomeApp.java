package com.sladamos.launcher.update;

import com.sladamos.launcher.update.module.ModuleVersions;

public record InstalledHomeApp(
        String coreVersion, ModuleVersions moduleVersions, InstallationHistory installationHistory) {}
