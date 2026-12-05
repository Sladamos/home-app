package com.sladamos.launcher.update;

import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

public class UpdatesAssembly {

    private static final URI RELEASES =
            URI.create("https://api.github.com/repos/Sladamos/home-app/releases?per_page=100");
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final String HOMEAPP_SIGNER = "DDCD336027AADDD43E96FB88C154B099B268ACDD";
    private static final String SYSTEM_ROOT = "SystemRoot";
    private static final String DEFAULT_SYSTEM_ROOT = "C:/Windows";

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
        ReleaseFeed releaseFeed =
                new ReleaseFeed(RELEASES, installedVersion.get().isTestBuild());
        GitHubReleases gitHubReleases = new GitHubReleases(httpClient, releaseFeed);
        UpdateCheck updateCheck = new UpdateCheck(gitHubReleases, installedVersion.get());
        InstallerDownload installerDownload = new InstallerDownload(httpClient, updatePlaces.updatesFolder());
        InstallerStart installerStart =
                new InstallerStart(updatePlaces.updatesFolder(), updatePlaces.installedApplication());
        InstallerSignature installerSignature = new InstallerSignature(windowsPowerShell(), HOMEAPP_SIGNER);
        SignedInstallerDownload signedInstallerDownload =
                new SignedInstallerDownload(installerDownload, installerSignature);
        UpdateInstallation updateInstallation = new UpdateInstallation(signedInstallerDownload, installerStart);
        return new GitHubUpdates(updateCheck, updateInstallation);
    }

    private Path windowsPowerShell() {
        String systemRoot = System.getenv().getOrDefault(SYSTEM_ROOT, DEFAULT_SYSTEM_ROOT);
        return Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
    }
}
