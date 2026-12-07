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
        ModuleShelf moduleShelf = new ModuleShelf(placesOf(moduleSearch));
        Optional<AppVersion> coreVersion = appVersionReader.read(moduleSearch.coreVersion());
        List<ModulePackage> loaded = moduleShelf.modulesFor(coreVersion);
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
        places.add(moduleSearch.downloadedModules());
        return places;
    }
}
