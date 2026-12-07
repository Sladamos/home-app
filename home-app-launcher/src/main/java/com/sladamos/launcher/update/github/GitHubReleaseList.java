package com.sladamos.launcher.update.github;

import com.sladamos.launcher.update.ReleaseSource;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.stream.StreamSupport;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

public class GitHubReleaseList {

    private static final String USER_AGENT = "HomeApp-updater";
    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final int OK = 200;

    private final HttpClient httpClient;
    private final ReleaseSource releaseSource;
    private final boolean withTestBuilds;
    private final ObjectMapper objectMapper = JsonMapper.builder().build();

    public GitHubReleaseList(HttpClient httpClient, GitHubReleaseFeed releaseFeed) {
        this.httpClient = httpClient;
        this.releaseSource = releaseFeed.releaseSource();
        this.withTestBuilds = releaseFeed.withTestBuilds();
    }

    public List<JsonNode> releases() {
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
                    .toList();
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
}
