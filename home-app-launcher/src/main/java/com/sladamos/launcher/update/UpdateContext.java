package com.sladamos.launcher.update;

import com.sladamos.launcher.update.github.GitHubReleaseFeed;
import java.net.http.HttpClient;

public record UpdateContext(
        HttpClient httpClient,
        UpdateSettings updateSettings,
        GitHubReleaseFeed releaseFeed,
        AppVersion installedVersion,
        UpdatePlaces updatePlaces) {}
