package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.module.ModuleChoice;
import com.sladamos.launcher.module.ModuleDescription;
import com.sladamos.launcher.module.ModulePackage;
import com.sladamos.launcher.update.DownloadProgress;
import com.sladamos.launcher.update.UpdateFailedException;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.BinaryOperator;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModuleChoiceService {

    private static final Logger log = LoggerFactory.getLogger(ModuleChoiceService.class);
    private static final BinaryOperator<ModulePackage> NEWER =
            BinaryOperator.maxBy(Comparator.comparing(ModulePackage::version));

    private final ModuleChoiceParts parts;

    public ModuleChoiceService(ModuleChoiceParts parts) {
        this.parts = parts;
    }

    public ModuleOptions options() {
        ModuleChoice moduleChoice = parts.chosenModules().read();
        Map<String, ModulePackage> installed = newestInstalled();
        List<ModuleOption> options = new ArrayList<>();
        installed.values().forEach(modulePackage -> options.add(installedOption(modulePackage, moduleChoice)));
        boolean publishedKnown = true;
        try {
            List<ModuleRelease> published = parts.publishedModules().newestOfEach();
            published.stream()
                    .filter(release -> !installed.containsKey(release.moduleId()))
                    .map(this::publishedOption)
                    .flatMap(Optional::stream)
                    .forEach(options::add);
        } catch (UpdateFailedException exception) {
            log.warn("Could not look for modules to download: {}", exception.getMessage());
            publishedKnown = false;
        }
        List<ModuleOption> sorted =
                options.stream().sorted(Comparator.comparing(ModuleOption::id)).toList();
        return new ModuleOptions(sorted, publishedKnown);
    }

    public void choose(List<ModuleOption> chosenOptions, DownloadProgress downloadProgress) {
        if (chosenOptions.isEmpty()) {
            throw new NoModuleChosenException();
        }
        chosenOptions.stream().filter(option -> !option.available()).findFirst().ifPresent(option -> {
            throw new UnavailableModuleException(option.id());
        });
        for (ModuleOption option : chosenOptions) {
            if (option.installedVersion().isEmpty()) {
                ModuleRelease release = option.release().orElseThrow(() -> new UnavailableModuleException(option.id()));
                log.info(
                        "Downloading the module {} {} chosen for the first time",
                        release.moduleId(),
                        release.version().text());
                parts.moduleInstallation().installFirst(release, downloadProgress);
            }
        }
        Set<String> chosenIds =
                chosenOptions.stream().map(ModuleOption::id).collect(Collectors.toCollection(TreeSet::new));
        ModuleChoice previousChoice = parts.chosenModules().read();
        parts.chosenModules().remember(chosenIds);
        logChange(previousChoice, chosenIds);
    }

    private void logChange(ModuleChoice previousChoice, Set<String> chosenIds) {
        Set<String> previousIds = new TreeSet<>(previousChoice.chosenIds().orElse(Set.of()));
        Set<String> added = new TreeSet<>(chosenIds);
        added.removeAll(previousIds);
        Set<String> removed = new TreeSet<>(previousIds);
        removed.removeAll(chosenIds);
        log.info("Modules chosen {} (before {}): added {}, removed {}", chosenIds, previousIds, added, removed);
    }

    private Map<String, ModulePackage> newestInstalled() {
        List<ModulePackage> available = parts.moduleVersions().available();
        return available.stream().collect(Collectors.toMap(ModulePackage::id, modulePackage -> modulePackage, NEWER));
    }

    private ModuleOption installedOption(ModulePackage modulePackage, ModuleChoice moduleChoice) {
        ModuleDescription description = new ModuleDescription(
                modulePackage.id(), modulePackage.version(), modulePackage.requiredCore(), modulePackage.names());
        boolean chosen = moduleChoice.includes(modulePackage.id());
        return new ModuleOption(description, Optional.of(modulePackage.version()), Optional.empty(), chosen, true);
    }

    private Optional<ModuleOption> publishedOption(ModuleRelease release) {
        Optional<ModuleDescription> description = parts.descriptionSource().describe(release);
        return description.map(found -> new ModuleOption(
                found, Optional.empty(), Optional.of(release), false, found.worksWith(parts.coreVersion())));
    }
}
