package com.sladamos.launcher;

public class HomeAppLauncher {

    public static void main(String[] args) {
        HomeAppFolderLocator homeAppFolderLocator = new HomeAppFolderLocator();
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(System.getenv(), System.getProperty("user.home"));
        InstanceRegistry instanceRegistry = new InstanceRegistry(homeAppFolder);
        DesktopStart desktopStart = new DesktopStart(instanceRegistry, new TrayDesktopShell());
        desktopStart.launch(new SpringApplicationStarter(args));
    }
}
