package com.sladamos.launcher.update.github;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.AppVersionReader;
import com.sladamos.launcher.update.PublishedRelease;
import com.sladamos.launcher.update.ReleaseCatalog;
import com.sladamos.launcher.update.ReleaseInstaller;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import tools.jackson.databind.JsonNode;

public class GitHubReleaseCatalog implements ReleaseCatalog {

    private static final String INSTALLER_EXTENSION = ".msi";
    private static final String NOTES_ENDING = "-changes.json";

    private final GitHubReleaseList releaseList;
    private final String tagPrefix;
    private final AppVersionReader appVersionReader = new AppVersionReader();

    public GitHubReleaseCatalog(HttpClient httpClient, GitHubReleaseFeed releaseFeed) {
        this.releaseList = new GitHubReleaseList(httpClient, releaseFeed);
        this.tagPrefix = releaseFeed.releaseSource().tagPrefix();
    }

    @Override
    public Optional<PublishedRelease> newestRelease() {
        List<JsonNode> releases = releaseList.releases();
        return releases.stream()
                .map(this::releaseOf)
                .flatMap(Optional::stream)
                .max(Comparator.comparing(PublishedRelease::version));
    }

    private Optional<PublishedRelease> releaseOf(JsonNode release) {
        GitHubAssets assets = new GitHubAssets(release);
        String tag = assets.tag();
        String versionText = tag.startsWith(tagPrefix) ? tag.substring(tagPrefix.length()) : tag;
        Optional<AppVersion> version = appVersionReader.read(versionText);
        Optional<ReleaseInstaller> installer = assets.checkedFile(name -> name.endsWith(INSTALLER_EXTENSION));
        Optional<URI> page = assets.page();
        if (version.isEmpty() || installer.isEmpty() || page.isEmpty()) {
            return Optional.empty();
        }
        Optional<URI> notes = assets.download(name -> name.endsWith(NOTES_ENDING));
        Instant published = assets.published();
        return Optional.of(new PublishedRelease(version.get(), page.get(), installer.get(), notes, published));
    }
}
