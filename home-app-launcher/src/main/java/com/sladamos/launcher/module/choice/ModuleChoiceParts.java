package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.module.ChosenModules;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleVersions;
import com.sladamos.launcher.update.module.PublishedModules;

public record ModuleChoiceParts(
        ChosenModules chosenModules,
        ModuleVersions moduleVersions,
        PublishedModules publishedModules,
        ModuleDescriptionSource descriptionSource,
        ModuleInstallation moduleInstallation,
        AppVersion coreVersion) {}
