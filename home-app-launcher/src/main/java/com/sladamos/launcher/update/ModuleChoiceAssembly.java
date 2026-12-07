package com.sladamos.launcher.update;

import com.sladamos.launcher.module.ChosenModules;
import com.sladamos.launcher.module.InstalledModules;
import com.sladamos.launcher.module.ModuleSearch;
import com.sladamos.launcher.module.choice.ModuleChoiceParts;
import com.sladamos.launcher.module.choice.ModuleChoiceService;
import com.sladamos.launcher.module.choice.ModuleDescriptionSource;
import com.sladamos.launcher.update.github.GitHubModuleReleaseCatalog;
import com.sladamos.launcher.update.module.ModuleInstallation;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.util.Optional;

public class ModuleChoiceAssembly {

    private final ModuleSearch moduleSearch;
    private final UpdatePlaces updatePlaces;
    private final AppVersionReader appVersionReader = new AppVersionReader();
    private final UpdateContexts updateContexts = new UpdateContexts();
    private final ModuleInstallations moduleInstallations = new ModuleInstallations();

    public ModuleChoiceAssembly(ModuleSearch moduleSearch, UpdatePlaces updatePlaces) {
        this.moduleSearch = moduleSearch;
        this.updatePlaces = updatePlaces;
    }

    public Optional<ModuleChoiceService> service() {
        Optional<AppVersion> coreVersion = appVersionReader.read(moduleSearch.coreVersion());
        if (coreVersion.isEmpty()) {
            return Optional.empty();
        }
        UpdateContext updateContext = updateContexts.contextFor(coreVersion.get(), updatePlaces);
        ModuleVersions moduleVersions = new InstalledModules().find(moduleSearch);
        GitHubModuleReleaseCatalog catalog =
                new GitHubModuleReleaseCatalog(updateContext.httpClient(), updateContext.releaseFeed());
        SmallDownload smallDownload = new SmallDownload(updateContext.httpClient());
        ModuleInstallation moduleInstallation = moduleInstallations.installationFor(updateContext);
        ChosenModules chosenModules =
                new ChosenModules(moduleSearch.modulePlaces().chosenModulesFile());
        ModuleChoiceParts parts = new ModuleChoiceParts(
                chosenModules,
                moduleVersions,
                catalog,
                new ModuleDescriptionSource(smallDownload),
                moduleInstallation,
                coreVersion.get());
        return Optional.of(new ModuleChoiceService(parts));
    }

    public ApplicationRestart restart() {
        return new ScriptedRestart(updatePlaces);
    }
}
