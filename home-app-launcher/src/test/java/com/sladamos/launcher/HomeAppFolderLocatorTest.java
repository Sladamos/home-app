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
    void usesTheProgramThatIsRunningWhereverItWasStartedFrom() {
        Map<String, String> environment = Map.of("ProgramFiles", "D:/Program Files");

        Path installedApplication =
                homeAppFolderLocator.installedApplication(environment, "E:/Test copy/HomeApp/HomeApp.exe");

        assertThat(installedApplication).isEqualTo(Path.of("E:/Test copy/HomeApp/HomeApp.exe"));
    }

    @Test
    void findsTheInstalledProgramInProgramFilesWhenNotStartedFromAnInstallation() {
        Map<String, String> environment = Map.of("ProgramFiles", "D:/Program Files");

        Path installedApplication = homeAppFolderLocator.installedApplication(environment, "");

        assertThat(installedApplication).isEqualTo(Path.of("D:/Program Files", "HomeApp", "HomeApp.exe"));
    }

    @Test
    void assumesTheUsualProgramFilesWhenWindowsDoesNotSayWhereTheyAre() {
        Path installedApplication = homeAppFolderLocator.installedApplication(Map.of(), " ");

        assertThat(installedApplication).isEqualTo(Path.of("C:/Program Files", "HomeApp", "HomeApp.exe"));
    }

    @Test
    void fallsBackToTheHomeFolderElsewhere() {
        HomeAppFolder homeAppFolder = homeAppFolderLocator.locate(Map.of(), "/home/reader");

        assertThat(homeAppFolder.path()).isEqualTo(Path.of("/home/reader", "HomeApp"));
    }
}
