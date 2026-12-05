package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.launcher.update.StubServer.StubAnswer;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class UpdateCheckTest {

    private static final String RELEASES = "/repos/Sladamos/home-app/releases";

    private final StubServer stubServer = new StubServer();
    private final HttpClient httpClient = HttpClient.newHttpClient();

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    private UpdateCheck checkFrom(String releases, AppVersion installedVersion) throws IOException {
        URI releaseList = stubServer.answering(RELEASES, new StubAnswer(200, fixture(releases)));
        ReleaseFeed releaseFeed = new ReleaseFeed(releaseList, installedVersion.isTestBuild());
        return new UpdateCheck(new GitHubReleases(httpClient, releaseFeed), installedVersion);
    }

    private UpdateCheck checkFromOneRelease(String release, AppVersion installedVersion) throws IOException {
        byte[] oneRelease = fixture(release);
        byte[] listOfOne =
                ("[" + new String(oneRelease, StandardCharsets.UTF_8) + "]").getBytes(StandardCharsets.UTF_8);
        URI releaseList = stubServer.answering(RELEASES, new StubAnswer(200, listOfOne));
        ReleaseFeed releaseFeed = new ReleaseFeed(releaseList, installedVersion.isTestBuild());
        return new UpdateCheck(new GitHubReleases(httpClient, releaseFeed), installedVersion);
    }

    private byte[] fixture(String name) throws IOException {
        try (InputStream input = getClass().getResourceAsStream("/updates/" + name)) {
            return input.readAllBytes();
        }
    }

    @Test
    void offersANewerReleaseWithItsInstallerAndChecksum() throws IOException {
        UpdateCheck updateCheck = checkFromOneRelease("release-1.4.0.json", new AppVersion(1, 3, 1));

        Optional<PublishedRelease> newerRelease = updateCheck.newerRelease();

        assertThat(newerRelease).isPresent();
        PublishedRelease release = newerRelease.get();
        assertThat(release.version()).isEqualTo(new AppVersion(1, 4, 0));
        assertThat(release.page()).hasToString("https://github.com/Sladamos/home-app/releases/tag/v1.4.0");
        assertThat(release.installer().name()).isEqualTo("HomeApp-1.4.0.msi");
        assertThat(release.installer().download())
                .hasToString("https://github.com/Sladamos/home-app/releases/download/v1.4.0/HomeApp-1.4.0.msi");
        assertThat(release.installer().size()).isEqualTo(131_072_000L);
        assertThat(release.installer().sha256()).isEqualTo("ab".repeat(32));
    }

    @Test
    void offersNothingWhenTheInstalledVersionIsTheNewest() throws IOException {
        UpdateCheck updateCheck = checkFromOneRelease("release-1.4.0.json", new AppVersion(1, 4, 0));

        assertThat(updateCheck.newerRelease()).isEmpty();
    }

    @Test
    void offersNothingForAReleaseWithoutAnInstaller() throws IOException {
        UpdateCheck updateCheck = checkFromOneRelease("release-1.3.1.json", new AppVersion(1, 3, 0));

        assertThat(updateCheck.newerRelease()).isEmpty();
    }

    @Test
    void offersATestBuildTheNewestPreReleaseFromTheListOfReleases() throws IOException {
        UpdateCheck updateCheck = checkFrom("releases-with-test-build.json", new AppVersion(0, 0, 12));

        Optional<PublishedRelease> newerRelease = updateCheck.newerRelease();

        assertThat(newerRelease).map(PublishedRelease::version).contains(new AppVersion(0, 0, 20));
        assertThat(newerRelease.get().installer().name()).isEqualTo("HomeApp-0.0.20.msi");
    }

    @Test
    void offersATestBuildNothingWhenItIsTheNewestWithAnInstaller() throws IOException {
        UpdateCheck updateCheck = checkFrom("releases-with-test-build.json", new AppVersion(0, 0, 20));

        assertThat(updateCheck.newerRelease()).isEmpty();
    }

    @Test
    void offersTheNewestDesktopReleaseAndSkipsPhoneReleases() throws IOException {
        UpdateCheck updateCheck = checkFrom("releases-of-both-apps.json", new AppVersion(1, 5, 5));

        Optional<PublishedRelease> newerRelease = updateCheck.newerRelease();

        assertThat(newerRelease).map(PublishedRelease::version).contains(new AppVersion(1, 6, 0));
        assertThat(newerRelease.get().installer().name()).isEqualTo("HomeApp-1.6.0.msi");
    }

    @Test
    void offersNothingWhenOnlyThePhoneAppHasANewerRelease() throws IOException {
        UpdateCheck updateCheck = checkFrom("releases-of-both-apps.json", new AppVersion(1, 6, 0));

        assertThat(updateCheck.newerRelease()).isEmpty();
    }

    @Test
    void tellsWhenGitHubCannotBeAsked() {
        URI missing = stubServer.answering("/elsewhere", new StubAnswer(200, new byte[0]));
        ReleaseFeed releaseFeed = new ReleaseFeed(missing.resolve(RELEASES), false);
        UpdateCheck updateCheck = new UpdateCheck(new GitHubReleases(httpClient, releaseFeed), new AppVersion(1, 3, 1));

        assertThatThrownBy(updateCheck::newerRelease).isInstanceOf(UpdateFailedException.class);
    }
}
