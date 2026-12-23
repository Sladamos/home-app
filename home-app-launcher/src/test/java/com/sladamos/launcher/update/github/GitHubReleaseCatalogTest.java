package com.sladamos.launcher.update.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.launcher.update.AppVersion;
import com.sladamos.launcher.update.PublishedRelease;
import com.sladamos.launcher.update.ReleaseSource;
import com.sladamos.launcher.update.StubServer;
import com.sladamos.launcher.update.StubServer.StubAnswer;
import com.sladamos.launcher.update.UpdateFailedException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GitHubReleaseCatalogTest {

    private static final String RELEASES = "/repos/Sladamos/home-app/releases";
    private static final String DESKTOP_TAG_PREFIX = "books-pc-";
    private static final String CORE_TAG_PREFIX = "core-pc-";
    private static final boolean REAL_VERSION = false;
    private static final boolean TEST_BUILD = true;

    private final StubServer stubServer = new StubServer();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    private GitHubReleaseCatalog catalogOf(byte[] releases, boolean withTestBuilds) {
        return catalogOf(releases, DESKTOP_TAG_PREFIX, withTestBuilds);
    }

    private GitHubReleaseCatalog catalogOf(byte[] releases, String tagPrefix, boolean withTestBuilds) {
        URI releaseList = stubServer.answering(RELEASES, new StubAnswer(200, releases));
        ReleaseSource releaseSource = new ReleaseSource(releaseList, tagPrefix);
        return new GitHubReleaseCatalog(httpClient, new GitHubReleaseFeed(releaseSource, withTestBuilds));
    }

    private byte[] listOfOne(String release) throws IOException {
        String oneRelease = new String(fixture(release), StandardCharsets.UTF_8);
        return ("[" + oneRelease + "]").getBytes(StandardCharsets.UTF_8);
    }

    private byte[] fixture(String name) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/updates/" + name)) {
            return input.readAllBytes();
        }
    }

    @Test
    void readsTheReleaseWithItsInstallerAndChecksum() throws IOException {
        GitHubReleaseCatalog releaseCatalog = catalogOf(listOfOne("release-1.4.0.json"), REAL_VERSION);

        Optional<PublishedRelease> newestRelease = releaseCatalog.newestRelease();

        assertThat(newestRelease).isPresent();
        PublishedRelease release = newestRelease.get();
        assertThat(release.version()).isEqualTo(new AppVersion(1, 4, 0));
        assertThat(release.page()).hasToString("https://github.com/Sladamos/home-app/releases/tag/v1.4.0");
        assertThat(release.installer().name()).isEqualTo("HomeApp-1.4.0.msi");
        assertThat(release.installer().download())
                .hasToString("https://github.com/Sladamos/home-app/releases/download/v1.4.0/HomeApp-1.4.0.msi");
        assertThat(release.installer().size()).isEqualTo(131_072_000L);
        assertThat(release.installer().sha256()).isEqualTo("ab".repeat(32));
        assertThat(release.published()).isEqualTo(Instant.parse("2026-12-04T14:38:21Z"));
    }

    @Test
    void skipsAReleaseWithoutAnInstaller() throws IOException {
        GitHubReleaseCatalog releaseCatalog = catalogOf(listOfOne("release-1.3.1.json"), REAL_VERSION);

        assertThat(releaseCatalog.newestRelease()).isEmpty();
    }

    @Test
    void showsATestBuildTheNewestPreRelease() throws IOException {
        GitHubReleaseCatalog releaseCatalog = catalogOf(fixture("releases-with-test-build.json"), TEST_BUILD);

        Optional<PublishedRelease> newestRelease = releaseCatalog.newestRelease();

        assertThat(newestRelease).map(PublishedRelease::version).contains(new AppVersion(0, 0, 20));
        assertThat(newestRelease.get().installer().name()).isEqualTo("HomeApp-0.0.20.msi");
    }

    @Test
    void picksTheNewestDesktopReleaseAndSkipsPhoneReleasesAndTestBuilds() throws IOException {
        GitHubReleaseCatalog releaseCatalog = catalogOf(fixture("releases-of-both-apps.json"), REAL_VERSION);

        Optional<PublishedRelease> newestRelease = releaseCatalog.newestRelease();

        assertThat(newestRelease).map(PublishedRelease::version).contains(new AppVersion(1, 6, 0));
        assertThat(newestRelease.get().installer().name()).isEqualTo("HomeApp-1.6.0.msi");
    }

    @Test
    void givesTheCoreTheNewestCoreReleaseAndNotTheBridgeForOlderVersions() throws IOException {
        GitHubReleaseCatalog releaseCatalog =
                catalogOf(fixture("releases-after-the-rename.json"), CORE_TAG_PREFIX, REAL_VERSION);

        Optional<PublishedRelease> newestRelease = releaseCatalog.newestRelease();

        assertThat(newestRelease).map(PublishedRelease::version).contains(new AppVersion(2, 1, 0));
        assertThat(newestRelease.get().page())
                .hasToString("https://github.com/Sladamos/home-app/releases/tag/core-pc-v2.1.0");
    }

    @Test
    void bringsAVersionReadingDesktopReleasesToTheCoreThroughTheBridgeRelease() throws IOException {
        GitHubReleaseCatalog releaseCatalog = catalogOf(fixture("releases-after-the-rename.json"), REAL_VERSION);

        Optional<PublishedRelease> newestRelease = releaseCatalog.newestRelease();

        assertThat(newestRelease).map(PublishedRelease::version).contains(new AppVersion(2, 0, 0));
        assertThat(newestRelease.get().installer().name()).isEqualTo("HomeApp-2.0.0.msi");
        assertThat(newestRelease.get().page())
                .hasToString("https://github.com/Sladamos/home-app/releases/tag/books-pc-v2.0.0");
    }

    @Test
    void tellsWhenGitHubCannotBeAsked() {
        URI missing = stubServer.answering("/elsewhere", new StubAnswer(200, new byte[0]));
        ReleaseSource releaseSource = new ReleaseSource(missing.resolve(RELEASES), DESKTOP_TAG_PREFIX);
        GitHubReleaseCatalog releaseCatalog =
                new GitHubReleaseCatalog(httpClient, new GitHubReleaseFeed(releaseSource, REAL_VERSION));

        assertThatThrownBy(releaseCatalog::newestRelease).isInstanceOf(UpdateFailedException.class);
    }
}
