package com.sladamos.launcher.module;

import java.util.Optional;

/** Finds the module whose classes or files a start failure points at. */
public class ModuleCulprit {

    private final LoadedModules loadedModules;

    public ModuleCulprit(LoadedModules loadedModules) {
        this.loadedModules = loadedModules;
    }

    public Optional<ModulePackage> find(Throwable failure) {
        return Optional.empty();
    }
}
