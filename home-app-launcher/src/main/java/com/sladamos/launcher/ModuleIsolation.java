package com.sladamos.launcher;

import com.sladamos.launcher.module.ModulePackage;
import java.util.List;

/** Starts HomeApp again without a module that breaks the start, or with its earlier version. */
public class ModuleIsolation implements ApplicationStarter {

    private final ModuleIsolationParts parts;
    private final List<ModulePackage> modulePackages;

    public ModuleIsolation(ModuleIsolationParts parts, List<ModulePackage> modulePackages) {
        this.parts = parts;
        this.modulePackages = modulePackages;
    }

    @Override
    public RunningApplication start() {
        return parts.moduleStarter().start(modulePackages);
    }
}
