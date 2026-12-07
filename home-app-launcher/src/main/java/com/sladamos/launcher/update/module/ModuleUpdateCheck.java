package com.sladamos.launcher.update.module;

import com.sladamos.launcher.module.ModulePackage;
import java.util.List;
import java.util.Optional;

public class ModuleUpdateCheck {

    private final ModuleReleaseCatalog moduleReleaseCatalog;
    private final List<ModulePackage> installedModules;

    public ModuleUpdateCheck(ModuleReleaseCatalog moduleReleaseCatalog, List<ModulePackage> installedModules) {
        this.moduleReleaseCatalog = moduleReleaseCatalog;
        this.installedModules = installedModules;
    }

    public List<AvailableModuleUpdate> newerReleases() {
        List<String> moduleIds =
                installedModules.stream().map(ModulePackage::id).toList();
        List<ModuleRelease> newestReleases = moduleReleaseCatalog.newestReleases(moduleIds);
        return newestReleases.stream()
                .map(this::updateFor)
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<AvailableModuleUpdate> updateFor(ModuleRelease release) {
        return installedModules.stream()
                .filter(installed -> installed.id().equals(release.moduleId()))
                .filter(installed -> release.version().isNewerThan(installed.version()))
                .findFirst()
                .map(installed -> new AvailableModuleUpdate(installed, release));
    }
}
