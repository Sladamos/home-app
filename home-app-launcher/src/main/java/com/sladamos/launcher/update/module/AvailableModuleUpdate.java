package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;

public record AvailableModuleUpdate(ModulePackage installed, ModuleRelease release) {}
