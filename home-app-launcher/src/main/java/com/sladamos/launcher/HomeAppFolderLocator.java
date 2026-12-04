package com.sladamos.launcher;

import java.nio.file.Path;
import java.util.Map;

public class HomeAppFolderLocator {

    private static final String LOCAL_APP_DATA = "LOCALAPPDATA";
    private static final String FOLDER_NAME = "HomeApp";
    private static final String PROGRAM_FOLDER = "HomeApp Program";

    public HomeAppFolder locate(Map<String, String> environment, String userHome) {
        String baseFolder = environment.getOrDefault(LOCAL_APP_DATA, userHome);
        Path homeAppPath = Path.of(baseFolder, FOLDER_NAME);
        return new HomeAppFolder(homeAppPath);
    }

    public Path installedApplication(Map<String, String> environment, String userHome) {
        String baseFolder = environment.getOrDefault(LOCAL_APP_DATA, userHome);
        return Path.of(baseFolder, PROGRAM_FOLDER, FOLDER_NAME + ".exe");
    }
}
