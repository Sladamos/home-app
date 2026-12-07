package com.sladamos.launcher.update.github;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.ReleaseSource;
import com.sladamos.launcher.update.StubServer;
import com.sladamos.launcher.update.StubServer.StubAnswer;
import com.sladamos.launcher.update.module.ModuleRelease;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GitHubModuleReleaseCatalogTest {

    private static final String RELEASES = "/repos/Sladamos/home-app/releases";

    private final StubServer stubServer = new StubServer();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    private GitHubModuleReleaseCatalog catalog() throws IOException {
        URI releaseList = stubServer.answering(RELEASES, new StubAnswer(200, fixture()));
        ReleaseSource releaseSource = new ReleaseSource(releaseList, "books-pc-");
        return new GitHubModuleReleaseCatalog(httpClient, new GitHubReleaseFeed(releaseSource, false));
    }

    private byte[] fixture() throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/updates/releases-with-modules.json")) {
            return input.readAllBytes();
        }
    }

    @Test
    void findsTheNewestPublishedReleaseOfAnInstalledModule() throws IOException {
        List<ModuleRelease> releases = catalog().newestReleases(List.of("books"));

        assertThat(releases).hasSize(1);
        ModuleRelease release = releases.getFirst();
        assertThat(release.version()).isEqualTo(new AppVersion(2, 1, 0));
        assertThat(release.packageFile().name()).isEqualTo("HomeApp-books-2.1.0.zip");
        assertThat(release.packageFile().sha256()).isEqualTo("aa11");
        assertThat(release.signature()).isEqualTo(URI.create("https://example.org/HomeApp-books-2.1.0.zip.sig"));
        assertThat(release.notes())
                .isEqualTo(Optional.of(URI.create("https://example.org/HomeApp-books-2.1.0-changes.json")));
    }

    @Test
    void skipsAModuleReleaseWithoutASignature() throws IOException {
        List<ModuleRelease> releases = catalog().newestReleases(List.of("finance"));

        assertThat(releases).isEmpty();
    }

    @Test
    void looksOnlyForModulesThatAreInstalled() throws IOException {
        List<ModuleRelease> releases = catalog().newestReleases(List.of("garden"));

        assertThat(releases).isEmpty();
    }

    @Test
    void doesNotAskGitHubWithoutInstalledModules() {
        GitHubReleaseFeed nowhere =
                new GitHubReleaseFeed(new ReleaseSource(URI.create("http://localhost:9/releases"), ""), false);
        GitHubModuleReleaseCatalog catalog = new GitHubModuleReleaseCatalog(httpClient, nowhere);

        assertThat(catalog.newestReleases(List.of())).isEmpty();
    }
}
