package com.sladamos.launcher.update.github;

import com.sladamos.launcher.update.ReleaseInstaller;
import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;
import tools.jackson.databind.JsonNode;

public class GitHubAssets {

    private static final String SHA_256 = "sha256:";

    private final JsonNode release;

    public GitHubAssets(JsonNode release) {
        this.release = release;
    }

    public Optional<ReleaseInstaller> checkedFile(Predicate<String> name) {
        return assetNamed(name)
                .filter(asset -> asset.path("digest").asString("").startsWith(SHA_256))
                .map(asset -> new ReleaseInstaller(
                        asset.path("name").asString(),
                        URI.create(asset.path("browser_download_url").asString()),
                        asset.path("size").asLong(),
                        asset.path("digest").asString().substring(SHA_256.length())));
    }

    public Optional<URI> download(Predicate<String> name) {
        return assetNamed(name)
                .map(asset -> asset.path("browser_download_url").asString(""))
                .filter(address -> !address.isBlank())
                .map(URI::create);
    }

    public Instant published() {
        String published = release.path("published_at").asString("");
        try {
            return published.isBlank() ? Instant.EPOCH : Instant.parse(published);
        } catch (DateTimeParseException exception) {
            return Instant.EPOCH;
        }
    }

    public Optional<URI> page() {
        String page = release.path("html_url").asString("");
        return page.isBlank() ? Optional.empty() : Optional.of(URI.create(page));
    }

    public String tag() {
        return release.path("tag_name").asString("");
    }

    private Optional<JsonNode> assetNamed(Predicate<String> name) {
        JsonNode assets = release.path("assets");
        return StreamSupport.stream(assets.spliterator(), false)
                .filter(asset -> name.test(asset.path("name").asString("")))
                .findFirst();
    }
}
