package com.sladamos.launcher.update;

import java.util.Optional;

public class UpdateCheck {

    private final GitHubReleases gitHubReleases;
    private final AppVersion installedVersion;

    public UpdateCheck(GitHubReleases gitHubReleases, AppVersion installedVersion) {
        this.gitHubReleases = gitHubReleases;
        this.installedVersion = installedVersion;
    }

    public AppVersion installedVersion() {
        return installedVersion;
    }

    public Optional<PublishedRelease> newerRelease() {
        Optional<PublishedRelease> latest = gitHubReleases.latest();
        return latest.filter(release -> release.version().isNewerThan(installedVersion));
    }
}
