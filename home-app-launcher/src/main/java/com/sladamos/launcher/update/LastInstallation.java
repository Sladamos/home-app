package com.sladamos.launcher.update;

import java.nio.file.Path;

public class LastInstallation {

    private final Path updatesFolder;

    public LastInstallation(Path updatesFolder) {
        this.updatesFolder = updatesFolder;
    }

    public InstallationOutcome outcome() {
        return InstallationOutcome.NONE;
    }
}
