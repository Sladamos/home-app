package com.sladamos.launcher.update.module;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ReleaseInstaller;
import java.net.URI;
import java.util.Optional;

public record ModuleRelease(
        String moduleId, AppVersion version, ReleaseInstaller packageFile, URI signature, Optional<URI> notes) {}
