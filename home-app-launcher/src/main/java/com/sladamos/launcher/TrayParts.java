package com.sladamos.launcher;

import com.sladamos.launcher.update.ModuleChoiceAssembly;
import com.sladamos.launcher.update.Updates;

public record TrayParts(
        HomeAppFolder homeAppFolder,
        Updates updates,
        ModuleChoiceAssembly moduleChoiceAssembly,
        ModuleTroubles moduleTroubles) {}
