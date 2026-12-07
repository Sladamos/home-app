package com.sladamos.launcher.module;

import com.sladamos.launcher.update.AppVersion;
import java.nio.file.Path;

public record ModulePackage(ModuleNames names, String id, AppVersion version, AppVersion requiredCore, Path folder) {

    public Path libraryFolder() {
        return folder.resolve("lib");
    }

    public Path notesFile() {
        return folder.resolve("changes.json");
    }

    public Path webFolder() {
        return folder.resolve("web");
    }

    public boolean worksWith(AppVersion coreVersion) {
        return coreVersion.isTestBuild() || !requiredCore.isNewerThan(coreVersion);
    }
}
