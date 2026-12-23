package com.sladamos.launcher.update.module;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ReleaseInstaller;
import java.net.URI;
import java.time.Instant;
import java.util.Optional;

public record ModuleRelease(
        String moduleId,
        AppVersion version,
        ReleaseInstaller packageFile,
        ModuleReleaseFiles releaseFiles,
        Instant published) {

    public URI signature() {
        return releaseFiles.signature();
    }

    public Optional<URI> notes() {
        return releaseFiles.notes();
    }

    public Optional<URI> description() {
        return releaseFiles.description();
    }
}
