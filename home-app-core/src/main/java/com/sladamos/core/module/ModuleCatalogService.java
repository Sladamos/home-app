package com.sladamos.core.module;

import com.sladamos.core.HomeAppModule;
import com.sladamos.core.ModuleDescription;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class ModuleCatalogService {

    private final List<ModuleDescription> installedModules;

    public ModuleCatalogService(List<HomeAppModule> homeAppModules) {
        this.installedModules = homeAppModules.stream()
                .map(HomeAppModule::description)
                .sorted(Comparator.comparing(ModuleDescription::id))
                .toList();
    }

    public List<ModuleDescription> installedModules() {
        return installedModules;
    }

    public Optional<ModuleDescription> firstModule() {
        return installedModules.stream().findFirst();
    }
}
