package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HomeAppFolderLocatorTest {

    private final HomeAppFolderLocator homeAppFolderLocator = new HomeAppFolderLocator();

    @Test
    void usesLocalAppDataOnWindows() {
        Map<String, String> environment = Map.of("LOCALAPPDATA", "C:/Users/reader/AppData/Local");

        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(environment, "C:/Users/reader");

        assertThat(homeAppFolder.path()).isEqualTo(Path.of("C:/Users/reader/AppData/Local", "HomeApp"));
    }

    @Test
    void keepsTheLogsNextToTheConfiguration() {
        Map<String, String> environment = Map.of("LOCALAPPDATA", "C:/Users/reader/AppData/Local");

        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(environment, "C:/Users/reader");

        assertThat(homeAppFolder.logFolder()).isEqualTo(Path.of("C:/Users/reader/AppData/Local", "HomeApp", "logs"));
    }

    @Test
    void findsTheInstalledProgramOutsideTheFolderWithTheLibrary() {
        Map<String, String> environment = Map.of("LOCALAPPDATA", "C:/Users/reader/AppData/Local");

        Path installedApplication = homeAppFolderLocator.installedApplication(environment, "C:/Users/reader");
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(environment, "C:/Users/reader");

        assertThat(installedApplication)
                .isEqualTo(Path.of("C:/Users/reader/AppData/Local", "HomeApp Program", "HomeApp.exe"));
        assertThat(installedApplication.startsWith(homeAppFolder.path())).isFalse();
    }

    @Test
    void fallsBackToTheHomeFolderElsewhere() {
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(Map.of(), "/home/reader");

        assertThat(homeAppFolder.path()).isEqualTo(Path.of("/home/reader", "HomeApp"));
    }
}
