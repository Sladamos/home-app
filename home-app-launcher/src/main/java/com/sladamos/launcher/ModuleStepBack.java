package com.sladamos.launcher;

import com.sladamos.launcher.module.ModulePackage;
import java.util.Optional;

/** Sets a module version that never started aside and gives the version before it, if there is one. */
public interface ModuleStepBack {

    Optional<ModulePackage> previousOf(ModulePackage brokenModule);
}
