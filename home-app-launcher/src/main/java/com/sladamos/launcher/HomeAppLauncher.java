package com.sladamos.launcher;

public class HomeAppLauncher {

    private static final int START_FAILED = 1;

    public static void main(String[] args) {
        HomeAppFolderLocator homeAppFolderLocator = new HomeAppFolderLocator();
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(System.getenv(), System.getProperty("user.home"));
        InstanceRegistry instanceRegistry = new InstanceRegistry(homeAppFolder);
        TrayDesktopShell trayDesktopShell = new TrayDesktopShell(homeAppFolder);
        DesktopStart desktopStart = new DesktopStart(instanceRegistry, trayDesktopShell);
        try {
            desktopStart.launch(new SpringApplicationStarter(args, homeAppFolder));
        } catch (RuntimeException startFailure) {
            System.exit(START_FAILED);
        }
    }
}
