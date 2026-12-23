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
import java.nio.charset.StandardCharsets;
import java.time.Instant;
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
        assertThat(release.description())
                .isEqualTo(Optional.of(URI.create("https://example.org/HomeApp-books-2.1.0.properties")));
        assertThat(release.published()).isEqualTo(Instant.parse("2026-12-20T09:15:00Z"));
    }

    @Test
    void takesAReleaseWithoutADateAsPublishedLongAgo() throws IOException {
        List<ModuleRelease> releases = catalog().newestReleases(List.of("garden"));

        assertThat(releases)
                .singleElement()
                .extracting(ModuleRelease::published)
                .isEqualTo(Instant.EPOCH);
    }

    @Test
    void findsTheNewestSignedReleaseOfEveryPublishedModule() throws IOException {
        List<ModuleRelease> releases = catalog().newestOfEach();

        assertThat(releases).extracting(ModuleRelease::moduleId).containsExactly("books", "garden");
        assertThat(releases)
                .extracting(ModuleRelease::version)
                .containsExactly(new AppVersion(2, 1, 0), new AppVersion(1, 0, 0));
    }

    @Test
    void knowsWhereToReadAboutAModuleThatIsNotInstalled() throws IOException {
        List<ModuleRelease> releases = catalog().newestOfEach();

        ModuleRelease garden = releases.getLast();
        assertThat(garden.description())
                .isEqualTo(Optional.of(URI.create("https://example.org/HomeApp-garden-1.0.0.properties")));
        assertThat(garden.packageFile().size()).isEqualTo(2097152L);
        assertThat(garden.notes()).isEmpty();
    }

    @Test
    void leavesTheDescriptionOutWhenTheReleaseHasNone() throws IOException {
        URI releaseList = stubServer.answering(RELEASES, new StubAnswer(200, olderBooksOnly()));
        ReleaseSource releaseSource = new ReleaseSource(releaseList, "books-pc-");
        GitHubModuleReleaseCatalog catalog =
                new GitHubModuleReleaseCatalog(httpClient, new GitHubReleaseFeed(releaseSource, false));

        List<ModuleRelease> releases = catalog.newestOfEach();

        assertThat(releases).extracting(ModuleRelease::description).containsExactly(Optional.empty());
    }

    @Test
    void skipsATestReleaseForAnInstalledHomeApp() {
        List<ModuleRelease> releases = catalogOf(testRelease(), false).newestOfEach();

        assertThat(releases).isEmpty();
    }

    @Test
    void offersATestReleaseToATestBuildOfHomeApp() {
        List<ModuleRelease> releases = catalogOf(testRelease(), true).newestOfEach();

        assertThat(releases).extracting(ModuleRelease::version).containsExactly(new AppVersion(0, 0, 41));
    }

    private GitHubModuleReleaseCatalog catalogOf(byte[] releaseList, boolean withTestBuilds) {
        URI address = stubServer.answering(RELEASES, new StubAnswer(200, releaseList));
        ReleaseSource releaseSource = new ReleaseSource(address, "books-pc-");
        return new GitHubModuleReleaseCatalog(httpClient, new GitHubReleaseFeed(releaseSource, withTestBuilds));
    }

    private byte[] testRelease() {
        String release =
                """
                [{"tag_name":"books-pc-v0.0.41","html_url":"https://example.org/books-pc-v0.0.41","draft":false,
                  "prerelease":true,"assets":[
                  {"name":"HomeApp-books-0.0.41.zip","size":10,"digest":"sha256:dd44",
                   "browser_download_url":"https://example.org/HomeApp-books-0.0.41.zip"},
                  {"name":"HomeApp-books-0.0.41.zip.sig","size":4,"digest":"sha256:ee55",
                   "browser_download_url":"https://example.org/HomeApp-books-0.0.41.zip.sig"}]}]
                """;
        return release.getBytes(StandardCharsets.UTF_8);
    }

    private byte[] olderBooksOnly() {
        String release =
                """
                [{"tag_name":"books-pc-v2.0.0","html_url":"https://example.org/books-pc-v2.0.0","draft":false,
                  "prerelease":false,"assets":[
                  {"name":"HomeApp-books-2.0.0.zip","size":10,"digest":"sha256:dd44",
                   "browser_download_url":"https://example.org/HomeApp-books-2.0.0.zip"},
                  {"name":"HomeApp-books-2.0.0.zip.sig","size":4,"digest":"sha256:ee55",
                   "browser_download_url":"https://example.org/HomeApp-books-2.0.0.zip.sig"}]}]
                """;
        return release.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void findsModulesOnlyInDesktopReleasesThatCarryAModulePackage() throws IOException {
        byte[] afterTheRename;
        try (InputStream input = getClass().getResourceAsStream("/updates/releases-after-the-rename.json")) {
            afterTheRename = input.readAllBytes();
        }

        List<ModuleRelease> releases = catalogOf(afterTheRename, false).newestOfEach();

        assertThat(releases).extracting(ModuleRelease::moduleId).containsExactly("books", "finance");
        assertThat(releases)
                .extracting(ModuleRelease::version)
                .containsExactly(new AppVersion(2, 1, 0), new AppVersion(1, 0, 0));
    }

    @Test
    void ignoresAModuleReleaseTaggedWithoutTheComputerMark() {
        String oldStyle =
                """
                [{"tag_name":"books-v2.3.0","html_url":"https://example.org/books-v2.3.0","draft":false,
                  "prerelease":false,"assets":[
                  {"name":"HomeApp-books-2.3.0.zip","size":10,"digest":"sha256:dd44",
                   "browser_download_url":"https://example.org/HomeApp-books-2.3.0.zip"},
                  {"name":"HomeApp-books-2.3.0.zip.sig","size":4,"digest":"sha256:ee55",
                   "browser_download_url":"https://example.org/HomeApp-books-2.3.0.zip.sig"}]}]
                """;

        List<ModuleRelease> releases =
                catalogOf(oldStyle.getBytes(StandardCharsets.UTF_8), false).newestOfEach();

        assertThat(releases).isEmpty();
    }

    @Test
    void skipsAModuleReleaseWithoutASignature() throws IOException {
        List<ModuleRelease> releases = catalog().newestReleases(List.of("finance"));

        assertThat(releases).isEmpty();
    }

    @Test
    void looksOnlyForModulesThatAreInstalled() throws IOException {
        List<ModuleRelease> releases = catalog().newestReleases(List.of("orchard"));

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
