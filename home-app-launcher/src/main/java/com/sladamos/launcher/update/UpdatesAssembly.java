package com.sladamos.launcher.update;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;

public class UpdatesAssembly {

    private static final URI LATEST_RELEASE =
            URI.create("https://api.github.com/repos/Sladamos/home-app/releases/latest");
    private static final URI ALL_RELEASES =
            URI.create("https://api.github.com/repos/Sladamos/home-app/releases?per_page=30");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private final AppVersionReader appVersionReader = new AppVersionReader();

    public Updates updatesFor(String installedVersionText, UpdatePlaces updatePlaces) {
        Optional<AppVersion> installedVersion = appVersionReader.read(installedVersionText);
        if (installedVersion.isEmpty()) {
            return new NoUpdates();
        }
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        URI releases = installedVersion.get().isTestBuild() ? ALL_RELEASES : LATEST_RELEASE;
        GitHubReleases gitHubReleases = new GitHubReleases(httpClient, releases);
        UpdateCheck updateCheck = new UpdateCheck(gitHubReleases, installedVersion.get());
        InstallerDownload installerDownload = new InstallerDownload(httpClient, updatePlaces.updatesFolder());
        InstallerStart installerStart =
                new InstallerStart(updatePlaces.updatesFolder(), updatePlaces.installedApplication());
        UpdateInstallation updateInstallation = new UpdateInstallation(installerDownload, installerStart);
        return new GitHubUpdates(updateCheck, updateInstallation);
    }
}
