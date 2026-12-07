package com.sladamos.launcher.module;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class InstalledModules {

    private static final String BUNDLED_MODULES = "app/modules";

    private final AppVersionReader appVersionReader = new AppVersionReader();

    public ModuleVersions find(ModuleSearch moduleSearch) {
        ModulePlaces modulePlaces = moduleSearch.modulePlaces();
        ModuleShelf moduleShelf = new ModuleShelf(placesOf(moduleSearch));
        Optional<AppVersion> coreVersion = appVersionReader.read(moduleSearch.coreVersion());
        ChosenModules chosenModules = new ChosenModules(modulePlaces.chosenModulesFile());
        ModuleChoice moduleChoice = chosenModules.read();
        List<ModulePackage> newestModules = moduleShelf.modulesFor(coreVersion);
        List<ModulePackage> chosenModulesFound = newestModules.stream()
                .filter(modulePackage -> moduleChoice.includes(modulePackage.id()))
                .toList();
        List<ModulePackage> loaded = chosenModulesFound.isEmpty() ? newestModules : chosenModulesFound;
        List<ModulePackage> available = moduleShelf.allModulesFor(coreVersion);
        return new ModuleVersions(loaded, available);
    }

    private List<Path> placesOf(ModuleSearch moduleSearch) {
        List<Path> places = new ArrayList<>();
        String application = moduleSearch.application();
        if (!application.isBlank()) {
            Path applicationFolder = Path.of(application).toAbsolutePath().getParent();
            places.add(applicationFolder.resolve(BUNDLED_MODULES));
        }
        places.add(moduleSearch.modulePlaces().downloadedModules());
        return places;
    }
}
