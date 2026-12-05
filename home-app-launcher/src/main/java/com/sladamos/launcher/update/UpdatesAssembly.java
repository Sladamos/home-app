package com.sladamos.launcher.update;

import com.sladamos.launcher.update.github.GitHubReleaseCatalog;
import com.sladamos.launcher.update.github.GitHubReleaseFeed;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;

public class UpdatesAssembly {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final String SYSTEM_ROOT = "SystemRoot";
    private static final String DEFAULT_SYSTEM_ROOT = "C:/Windows";

    private final AppVersionReader appVersionReader = new AppVersionReader();
    private final UpdateSettingsReader updateSettingsReader = new UpdateSettingsReader();

    public Updates updatesFor(String installedVersionText, UpdatePlaces updatePlaces) {
        Optional<AppVersion> installedVersion = appVersionReader.read(installedVersionText);
        if (installedVersion.isEmpty()) {
            return new NoUpdates();
        }
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        UpdateSettings updateSettings = updateSettingsReader.read();
        GitHubReleaseFeed releaseFeed = new GitHubReleaseFeed(
                updateSettings.releaseSource(), installedVersion.get().isTestBuild());
        ReleaseCatalog releaseCatalog = new GitHubReleaseCatalog(httpClient, releaseFeed);
        UpdateCheck updateCheck = new UpdateCheck(releaseCatalog, installedVersion.get());
        InstallerDownload installerDownload = new InstallerDownload(httpClient, updatePlaces.updatesFolder());
        InstallerStart installerStart =
                new InstallerStart(updatePlaces.updatesFolder(), updatePlaces.installedApplication());
        InstallerSignature installerSignature =
                new InstallerSignature(windowsPowerShell(), updateSettings.signerThumbprint());
        SignedInstallerDownload signedInstallerDownload =
                new SignedInstallerDownload(installerDownload, installerSignature);
        UpdateInstallation updateInstallation = new UpdateInstallation(signedInstallerDownload, installerStart);
        return new ReleaseUpdates(updateCheck, updateInstallation);
    }

    private Path windowsPowerShell() {
        String systemRoot = System.getenv().getOrDefault(SYSTEM_ROOT, DEFAULT_SYSTEM_ROOT);
        return Path.of(systemRoot, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
    }
}
