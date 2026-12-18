package com.sladamos.launcher.module.choice;

import com.sladamos.core.ModuleNames;
import com.sladamos.core.module.choice.application.ModuleChangeFailedException;
import com.sladamos.core.module.choice.application.ModuleManager;
import com.sladamos.core.module.choice.application.OfferedModule;
import com.sladamos.core.module.choice.application.OfferedModules;
import com.sladamos.launcher.update.UpdateFailedException;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LauncherModuleManager implements ModuleManager {

    private static final Logger log = LoggerFactory.getLogger(LauncherModuleManager.class);

    private final Supplier<ModuleChoiceService> currentModuleChoice;
    private final Runnable restartNow;

    public LauncherModuleManager(Supplier<ModuleChoiceService> currentModuleChoice, Runnable restartNow) {
        this.currentModuleChoice = currentModuleChoice;
        this.restartNow = restartNow;
    }

    @Override
    public OfferedModules offered() {
        ModuleOptions moduleOptions = currentModuleChoice.get().options();
        List<OfferedModule> modules =
                moduleOptions.options().stream().map(this::offeredModule).toList();
        return new OfferedModules(modules, moduleOptions.publishedKnown());
    }

    @Override
    public void turnOn(String moduleId) {
        ModuleChoiceService moduleChoiceService = currentModuleChoice.get();
        List<ModuleOption> options = moduleChoiceService.options().options();
        boolean known = options.stream().anyMatch(option -> option.id().equals(moduleId));
        if (!known) {
            UnavailableModuleException unknown = new UnavailableModuleException(moduleId);
            throw new ModuleChangeFailedException(moduleId, unknown);
        }
        Predicate<ModuleOption> wanted =
                option -> option.chosen() || option.id().equals(moduleId);
        List<ModuleOption> chosen = options.stream().filter(wanted).toList();
        try {
            moduleChoiceService.choose(chosen, percent -> log.debug("Downloading {}: {}%", moduleId, percent));
        } catch (UpdateFailedException | UnavailableModuleException exception) {
            throw new ModuleChangeFailedException(moduleId, exception);
        }
    }

    @Override
    public void turnOff(String moduleId) {
        ModuleChoiceService moduleChoiceService = currentModuleChoice.get();
        Predicate<ModuleOption> kept = option -> option.chosen() && !option.id().equals(moduleId);
        List<ModuleOption> chosen =
                moduleChoiceService.options().options().stream().filter(kept).toList();
        moduleChoiceService.choose(chosen, percent -> {});
    }

    @Override
    public void restart() {
        restartNow.run();
    }

    private OfferedModule offeredModule(ModuleOption option) {
        ModuleNames names = new ModuleNames(option.names().pl(), option.names().en());
        String version = option.description().version().text();
        String requiredCore = option.requiredCore().text();
        boolean installed = option.installedVersion().isPresent();
        return new OfferedModule(
                option.id(),
                names,
                version,
                requiredCore,
                installed,
                option.downloadBytes(),
                option.chosen(),
                option.available());
    }
}
