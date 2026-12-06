package com.sladamos.launcher;

import com.sladamos.launcher.setup.CloudCheck;
import com.sladamos.launcher.setup.ConfigFiles;
import com.sladamos.launcher.setup.CoverStorageCheck;
import com.sladamos.launcher.setup.DatabaseCheck;
import com.sladamos.launcher.setup.FirstStart;
import com.sladamos.launcher.setup.SetupResult;
import com.sladamos.launcher.setup.SetupWindow;
import com.sladamos.launcher.update.UpdatePlaces;
import com.sladamos.launcher.update.Updates;
import com.sladamos.launcher.update.UpdatesAssembly;
import java.nio.file.Path;
import java.util.Map;

public class HomeAppLauncher {

    private static final int START_FAILED = 1;
    private static final String INSTALLED_VERSION = "jpackage.app-version";

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler(new UncaughtFailureLog());
        HomeAppFolderLocator homeAppFolderLocator = new HomeAppFolderLocator();
        Map<String, String> environment = System.getenv();
        String userHome = System.getProperty("user.home");
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(environment, userHome);
        Path installedApplication = homeAppFolderLocator.installedApplication(environment);
        UpdatePlaces updatePlaces = new UpdatePlaces(homeAppFolder.updatesFolder(), installedApplication);
        UpdatesAssembly updatesAssembly = new UpdatesAssembly();
        Updates updates = updatesAssembly.updatesFor(System.getProperty(INSTALLED_VERSION, ""), updatePlaces);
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
            desktopStart.launch(new SpringApplicationStarter(args, homeAppFolder));
        } catch (RuntimeException startFailure) {
            System.exit(START_FAILED);
        }
    }
}
