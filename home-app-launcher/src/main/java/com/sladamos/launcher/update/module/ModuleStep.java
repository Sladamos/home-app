package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;

public record ModuleStep(ModulePackage rejected, ModulePackage previous) {}
