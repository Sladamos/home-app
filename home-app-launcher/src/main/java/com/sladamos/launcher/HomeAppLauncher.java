package com.sladamos.launcher;

import com.sladamos.launcher.module.InstalledModules;
import com.sladamos.launcher.module.ModuleSearch;
import com.sladamos.launcher.setup.CloudCheck;
import com.sladamos.launcher.setup.ConfigFiles;
import com.sladamos.launcher.setup.CoverStorageCheck;
import com.sladamos.launcher.setup.DatabaseCheck;
import com.sladamos.launcher.setup.FirstStart;
import com.sladamos.launcher.setup.SetupResult;
import com.sladamos.launcher.setup.SetupWindow;
import com.sladamos.launcher.update.InstalledHomeApp;
import com.sladamos.launcher.update.UpdatePlaces;
import com.sladamos.launcher.update.Updates;
import com.sladamos.launcher.update.UpdatesAssembly;
import com.sladamos.launcher.update.module.ModuleVersions;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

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
        Path installedApplication = homeAppFolderLocator.installedApplication(environment);
        String installedVersion = System.getProperty(INSTALLED_VERSION, "");
        String application = System.getProperty(APPLICATION, "");
        ModuleSearch moduleSearch = new ModuleSearch(application, installedVersion, homeAppFolder.modulesFolder());
        ModuleVersions moduleVersions = new InstalledModules().find(moduleSearch);
        UpdatePlaces updatePlaces =
                new UpdatePlaces(homeAppFolder.updatesFolder(), installedApplication, homeAppFolder.modulesFolder());
        InstalledHomeApp installedHomeApp = new InstalledHomeApp(installedVersion, moduleVersions);
        UpdatesAssembly updatesAssembly = new UpdatesAssembly();
        Updates updates = updatesAssembly.updatesFor(installedHomeApp, updatePlaces);
        FirstStart firstStart = new FirstStart(homeAppFolder);
        if (firstStart.needsSetup()) {
            ConfigFiles configFiles = new ConfigFiles(homeAppFolder.configFolder());
            CloudCheck cloudCheck = new CloudCheck(new DatabaseCheck(), new CoverStorageCheck());
            SetupWindow setupWindow = new SetupWindow(configFiles, cloudCheck);
            SetupResult setupResult = setupWindow.showAndWait();
            if (setupResult == SetupResult.CANCELLED) {
                System.exit(0);
            }
        }
        InstanceRegistry instanceRegistry = new InstanceRegistry(homeAppFolder);
        TrayDesktopShell trayDesktopShell = new TrayDesktopShell(homeAppFolder, updates);
        DesktopStart desktopStart = new DesktopStart(instanceRegistry, trayDesktopShell);
        try {
            StartSettings startSettings = new StartSettings(List.of(args), homeAppFolder, moduleVersions.loaded());
            desktopStart.launch(new SpringApplicationStarter(startSettings));
        } catch (RuntimeException startFailure) {
            System.exit(START_FAILED);
        }
    }
}
