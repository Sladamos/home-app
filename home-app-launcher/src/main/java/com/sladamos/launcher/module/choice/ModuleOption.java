package com.sladamos.launcher.module.choice;

import com.sladamos.launcher.module.ModuleDescription;
import com.sladamos.launcher.module.ModuleNames;
import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ReleaseInstaller;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.util.Optional;

public record ModuleOption(
        ModuleDescription description,
        Optional<AppVersion> installedVersion,
        Optional<ModuleRelease> release,
        boolean chosen,
        boolean available) {

    public String id() {
        return description.id();
    }

    public ModuleNames names() {
        return description.names();
    }

    public AppVersion requiredCore() {
        return description.requiredCore();
    }

    public long downloadBytes() {
        return release.map(ModuleRelease::packageFile)
                .map(ReleaseInstaller::size)
                .orElse(0L);
    }
}
