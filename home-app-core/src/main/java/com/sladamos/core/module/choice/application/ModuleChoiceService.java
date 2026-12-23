package com.sladamos.core.module.choice.application;

import com.sladamos.core.ModuleDescription;
import com.sladamos.core.module.ModuleCatalogService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class ModuleChoiceService {

    private static final ModuleChoiceView NO_CHOICE = new ModuleChoiceView(false, false, false, List.of());

    private final ModuleCatalogService moduleCatalogService;
    private Optional<ModuleManager> moduleManager = Optional.empty();

    public ModuleChoiceService(ModuleCatalogService moduleCatalogService) {
        this.moduleCatalogService = moduleCatalogService;
    }

    public synchronized void attach(ModuleManager newModuleManager) {
        moduleManager = Optional.of(newModuleManager);
    }

    public synchronized ModuleChoiceView choice() {
        return moduleManager.map(ModuleManager::offered).map(this::viewOf).orElse(NO_CHOICE);
    }

    public synchronized ModuleChoiceView turnOn(String moduleId) {
        ModuleManager manager = requireManager();
        manager.turnOn(moduleId);
        return choice();
    }

    public synchronized ModuleChoiceView turnOff(String moduleId) {
        ModuleManager manager = requireManager();
        OfferedModules offered = manager.offered();
        Set<String> chosen = chosenIn(offered);
        if (!chosen.contains(moduleId)) {
            return viewOf(offered);
        }
        if (chosen.size() == 1) {
            throw new LastModuleException(moduleId);
        }
        manager.turnOff(moduleId);
        return choice();
    }

    public synchronized void restart() {
        ModuleManager manager = requireManager();
        manager.restart();
    }

    private ModuleManager requireManager() {
        return moduleManager.orElseThrow(ModuleChoiceUnavailableException::new);
    }

    private ModuleChoiceView viewOf(OfferedModules offered) {
        Set<String> running = moduleCatalogService.installedModules().stream()
                .map(ModuleDescription::id)
                .collect(Collectors.toSet());
        boolean restartNeeded = !chosenIn(offered).equals(running);
        return new ModuleChoiceView(true, offered.downloadableKnown(), restartNeeded, offered.modules());
    }

    private Set<String> chosenIn(OfferedModules offered) {
        return offered.modules().stream()
                .filter(OfferedModule::chosen)
                .map(OfferedModule::id)
                .collect(Collectors.toSet());
    }
}
