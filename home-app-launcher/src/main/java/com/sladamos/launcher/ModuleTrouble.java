package com.sladamos.launcher;

import com.sladamos.launcher.module.ModulePackage;
import java.util.Optional;

/** A module that failed to start, and the earlier version HomeApp went back to, if any. */
public record ModuleTrouble(ModulePackage brokenModule, Optional<ModulePackage> previous) {}
