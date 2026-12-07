package com.sladamos.launcher.update;

import java.nio.file.Path;

public record UpdatePlaces(Path updatesFolder, Path installedApplication, Path modulesFolder) {

    public Path moduleDownloadsFolder() {
        return updatesFolder.resolve("modules");
    }

    public Path coreNotesFile() {
        Path applicationFolder = installedApplication.toAbsolutePath().getParent();
        return applicationFolder.resolve("app").resolve("changes.json");
    }
}
