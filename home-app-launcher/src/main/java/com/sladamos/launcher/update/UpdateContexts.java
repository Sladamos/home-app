package com.sladamos.launcher.update;

import com.sladamos.launcher.update.github.GitHubReleaseFeed;
import java.net.http.HttpClient;
import java.time.Duration;

public class UpdateContexts {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

    private final UpdateSettingsReader updateSettingsReader = new UpdateSettingsReader();

    public UpdateContext contextFor(AppVersion coreVersion, UpdatePlaces updatePlaces) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        UpdateSettings updateSettings = updateSettingsReader.read();
        GitHubReleaseFeed releaseFeed =
                new GitHubReleaseFeed(updateSettings.releaseSource(), coreVersion.isTestBuild());
        return new UpdateContext(httpClient, updateSettings, releaseFeed, coreVersion, updatePlaces);
    }
}
