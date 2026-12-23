package com.sladamos.launcher;

import com.sladamos.launcher.module.InstalledModules;
import com.sladamos.launcher.module.ModulePlaces;
import com.sladamos.launcher.module.ModuleSearch;
import com.sladamos.launcher.module.choice.ModuleChoiceService;
import com.sladamos.launcher.setup.CloudCheck;
import com.sladamos.launcher.setup.ConfigFiles;
import com.sladamos.launcher.setup.CoverStorageCheck;
import com.sladamos.launcher.setup.DatabaseCheck;
import com.sladamos.launcher.setup.FirstStart;
import com.sladamos.launcher.setup.SetupParts;
import com.sladamos.launcher.setup.SetupResult;
import com.sladamos.launcher.setup.SetupWindow;
import com.sladamos.launcher.update.InstallationHistory;
import com.sladamos.launcher.update.InstalledHomeApp;
import com.sladamos.launcher.update.ModuleChoiceAssembly;
import com.sladamos.launcher.update.UpdatePlaces;
import com.sladamos.launcher.update.Updates;
import com.sladamos.launcher.update.UpdatesAssembly;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class HomeAppLauncher {

    private static final int START_FAILED = 1;
    private static final String INSTALLED_VERSION = "jpackage.app-version";
    private static final String APPLICATION = "jpackage.app-path";

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler(new UncaughtFailureLog());
        HomeAppFolderLocator homeAppFolderLocator = new HomeAppFolderLocator();
        Map<String, String> environment = System.getenv();
        String userHome = System.getProperty("user.home");
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(environment, userHome);
        String installedVersion = System.getProperty(INSTALLED_VERSION, "");
        String application = System.getProperty(APPLICATION, "");
        Path installedApplication = homeAppFolderLocator.installedApplication(environment, application);
        ModulePlaces modulePlaces = new ModulePlaces(homeAppFolder.modulesFolder(), homeAppFolder.chosenModulesFile());
        ModuleSearch moduleSearch = new ModuleSearch(application, installedVersion, modulePlaces);
        UpdatePlaces updatePlaces = new UpdatePlaces(
                homeAppFolder.updatesFolder(),
                installedApplication,
                homeAppFolder.modulesFolder(),
                homeAppFolder.configFolder());
        ModuleChoiceAssembly moduleChoiceAssembly = new ModuleChoiceAssembly(moduleSearch, updatePlaces);
        FirstStart firstStart = new FirstStart(homeAppFolder);
        boolean needsSetup = firstStart.needsSetup();
        InstallationHistory installationHistory = needsSetup ? InstallationHistory.NEW : InstallationHistory.EARLIER;
        if (needsSetup) {
            ConfigFiles configFiles = new ConfigFiles(homeAppFolder.configFolder());
            CloudCheck cloudCheck = new CloudCheck(new DatabaseCheck(), new CoverStorageCheck());
            Optional<ModuleChoiceService> moduleChoiceService = moduleChoiceAssembly.service();
            SetupWindow setupWindow = new SetupWindow(new SetupParts(configFiles, cloudCheck, moduleChoiceService));
            SetupResult setupResult = setupWindow.showAndWait();
            if (setupResult == SetupResult.CANCELLED) {
                System.exit(0);
            }
        }
        ModuleVersions moduleVersions = new InstalledModules().find(moduleSearch);
        InstalledHomeApp installedHomeApp = new InstalledHomeApp(installedVersion, moduleVersions, installationHistory);
        UpdatesAssembly updatesAssembly = new UpdatesAssembly();
        Updates updates = updatesAssembly.updatesFor(installedHomeApp, updatePlaces);
        InstanceRegistry instanceRegistry = new InstanceRegistry(homeAppFolder);
        ModuleTroubles moduleTroubles = new ModuleTroubles();
        TrayParts trayParts = new TrayParts(homeAppFolder, updates, moduleChoiceAssembly, moduleTroubles);
        TrayDesktopShell trayDesktopShell = new TrayDesktopShell(trayParts);
        DesktopStart desktopStart = new DesktopStart(instanceRegistry, trayDesktopShell);
        try {
            StartSettings startSettings = new StartSettings(List.of(args), homeAppFolder);
            SpringApplicationStarter springApplicationStarter = new SpringApplicationStarter(startSettings);
            ModuleIsolationParts isolationParts =
                    new ModuleIsolationParts(springApplicationStarter, updates::stepBackFrom, moduleTroubles);
            desktopStart.launch(new ModuleIsolation(isolationParts, moduleVersions.loaded()));
        } catch (RuntimeException startFailure) {
            System.exit(START_FAILED);
        }
    }
}
