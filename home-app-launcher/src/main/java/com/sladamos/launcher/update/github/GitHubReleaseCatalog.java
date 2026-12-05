package com.sladamos.launcher.update.github;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import com.sladamos.launcher.update.PublishedRelease;
import com.sladamos.launcher.update.ReleaseCatalog;
import com.sladamos.launcher.update.ReleaseInstaller;
import com.sladamos.launcher.update.ReleaseSource;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.StreamSupport;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public class GitHubReleaseCatalog implements ReleaseCatalog {

    private static final String USER_AGENT = "HomeApp-updater";
    private static final String INSTALLER_EXTENSION = ".msi";
    private static final String SHA_256 = "sha256:";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final int OK = 200;

    private final HttpClient httpClient;
    private final ReleaseSource releaseSource;
    private final boolean withTestBuilds;
    private final ObjectMapper objectMapper = JsonMapper.builder().build();
    private final AppVersionReader appVersionReader = new AppVersionReader();

    public GitHubReleaseCatalog(HttpClient httpClient, GitHubReleaseFeed releaseFeed) {
        this.httpClient = httpClient;
        this.releaseSource = releaseFeed.releaseSource();
        this.withTestBuilds = releaseFeed.withTestBuilds();
    }

    @Override
    public Optional<PublishedRelease> newestRelease() {
        HttpRequest request = HttpRequest.newBuilder(releaseSource.releases())
                .timeout(TIMEOUT)
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();
        String body = bodyOf(request);
        try {
            JsonNode answer = objectMapper.readTree(body);
            return StreamSupport.stream(answer.spliterator(), false)
                    .filter(release -> !release.path("draft").asBoolean(false))
                    .filter(release ->
                            withTestBuilds || !release.path("prerelease").asBoolean(false))
                    .map(this::releaseOf)
                    .flatMap(Optional::stream)
                    .max(Comparator.comparing(PublishedRelease::version));
        } catch (JacksonException exception) {
            throw new UpdateFailedException("GitHub answered with something that is not a release", exception);
        }
    }

    private String bodyOf(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != OK) {
                throw new UpdateFailedException(
                        "GitHub answered " + response.statusCode() + " for " + releaseSource.releases());
            }
            return response.body();
        } catch (IOException exception) {
            throw new UpdateFailedException("Could not ask GitHub for the latest release", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new UpdateFailedException("Asking GitHub for the latest release was interrupted", exception);
        }
    }

    private Optional<PublishedRelease> releaseOf(JsonNode release) {
        String tag = release.path("tag_name").asString("");
        String tagPrefix = releaseSource.tagPrefix();
        String versionText = tag.startsWith(tagPrefix) ? tag.substring(tagPrefix.length()) : tag;
        Optional<AppVersion> version = appVersionReader.read(versionText);
        Optional<ReleaseInstaller> installer = installerOf(release);
        String page = release.path("html_url").asString("");
        if (version.isEmpty() || installer.isEmpty() || page.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new PublishedRelease(version.get(), URI.create(page), installer.get()));
    }

    private Optional<ReleaseInstaller> installerOf(JsonNode release) {
        JsonNode assets = release.path("assets");
        return StreamSupport.stream(assets.spliterator(), false)
                .filter(asset -> asset.path("name").asString("").endsWith(INSTALLER_EXTENSION))
                .filter(asset -> asset.path("digest").asString("").startsWith(SHA_256))
                .findFirst()
                .map(asset -> new ReleaseInstaller(
                        asset.path("name").asString(),
                        URI.create(asset.path("browser_download_url").asString()),
                        asset.path("size").asLong(),
                        asset.path("digest").asString().substring(SHA_256.length())));
    }
}
