package com.sladamos.launcher.update;

import java.util.Optional;

public class UpdateCheck {

    private final ReleaseCatalog releaseCatalog;
    private final AppVersion installedVersion;

    public UpdateCheck(ReleaseCatalog releaseCatalog, AppVersion installedVersion) {
        this.releaseCatalog = releaseCatalog;
        this.installedVersion = installedVersion;
    }

    public AppVersion installedVersion() {
        return installedVersion;
    }

    public Optional<PublishedRelease> newerRelease() {
        Optional<PublishedRelease> newestRelease = releaseCatalog.newestRelease();
        return newestRelease.filter(release -> release.version().isNewerThan(installedVersion));
    }
}
