package com.sladamos.launcher;

import java.nio.file.Path;
import java.util.Map;

public class HomeAppFolderLocator {

    private static final String LOCAL_APP_DATA = "LOCALAPPDATA";
    private static final String FOLDER_NAME = "HomeApp";
    private static final String PROGRAM_FILES = "ProgramFiles";
    private static final String DEFAULT_PROGRAM_FILES = "C:/Program Files";

    public HomeAppFolder locate(Map<String, String> environment, String userHome) {
        String baseFolder = environment.getOrDefault(LOCAL_APP_DATA, userHome);
        Path homeAppPath = Path.of(baseFolder, FOLDER_NAME);
        return new HomeAppFolder(homeAppPath);
    }

    public Path installedApplication(Map<String, String> environment, String runningApplication) {
        if (!runningApplication.isBlank()) {
            return Path.of(runningApplication);
        }
        String programFiles = environment.getOrDefault(PROGRAM_FILES, DEFAULT_PROGRAM_FILES);
        return Path.of(programFiles, FOLDER_NAME, FOLDER_NAME + ".exe");
    }
}
