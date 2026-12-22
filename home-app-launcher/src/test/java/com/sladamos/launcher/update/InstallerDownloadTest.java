package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.launcher.update.StubServer.StubAnswer;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class InstallerDownloadTest {

    private static final String INSTALLER = "/download/HomeApp-1.4.0.msi";

    private final StubServer stubServer = new StubServer();
    private final byte[] installerBytes = installerBytes();
    private final List<Integer> percents = new ArrayList<>();

    @TempDir
    private Path updatesFolder;

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    private byte[] installerBytes() {
        byte[] bytes = new byte[300_000];
        new Random(14).nextBytes(bytes);
        return bytes;
    }

    private String sha256Of(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private InstallerDownload installerDownload() {
        return new InstallerDownload(HttpClient.newHttpClient(), updatesFolder);
    }

    @Test
    void savesThePublishedInstallerAndShowsTheProgress() throws Exception {
        URI download = stubServer.answering(INSTALLER, new StubAnswer(200, installerBytes));
        ReleaseInstaller installer =
                new ReleaseInstaller("HomeApp-1.4.0.msi", download, installerBytes.length, sha256Of(installerBytes));

        Path saved = installerDownload().download(installer, new ChangedPercent(percents::add));

        assertThat(saved).isEqualTo(updatesFolder.resolve("HomeApp-1.4.0.msi"));
        assertThat(Files.readAllBytes(saved)).isEqualTo(installerBytes);
        assertThat(percents).isSorted().doesNotHaveDuplicates().endsWith(100);
    }

    @Test
    void refusesAnInstallerThatIsNotThePublishedOne() throws IOException {
        URI download = stubServer.answering(INSTALLER, new StubAnswer(200, installerBytes));
        ReleaseInstaller installer =
                new ReleaseInstaller("HomeApp-1.4.0.msi", download, installerBytes.length, "00".repeat(32));

        assertThatThrownBy(() -> installerDownload().download(installer, percents::add))
                .isInstanceOf(UpdateFailedException.class);
        try (var leftovers = Files.list(updatesFolder)) {
            assertThat(leftovers).isEmpty();
        }
    }

    @Test
    void usesTheInstallerDownloadedEarlierWithoutAskingGitHubAgain() throws Exception {
        Path downloadedEarlier = Files.write(updatesFolder.resolve("HomeApp-1.4.0.msi"), installerBytes);
        URI gone = stubServer.answering(INSTALLER, new StubAnswer(404, new byte[0]));
        ReleaseInstaller installer =
                new ReleaseInstaller("HomeApp-1.4.0.msi", gone, installerBytes.length, sha256Of(installerBytes));

        Path saved = installerDownload().download(installer, percents::add);

        assertThat(saved).isEqualTo(downloadedEarlier);
        assertThat(percents).containsExactly(100);
    }

    @Test
    void downloadsAgainWhenTheEarlierInstallerIsNotThePublishedOne() throws Exception {
        Files.writeString(updatesFolder.resolve("HomeApp-1.4.0.msi"), "broken earlier download");
        URI download = stubServer.answering(INSTALLER, new StubAnswer(200, installerBytes));
        ReleaseInstaller installer =
                new ReleaseInstaller("HomeApp-1.4.0.msi", download, installerBytes.length, sha256Of(installerBytes));

        Path saved = installerDownload().download(installer, percents::add);

        assertThat(Files.readAllBytes(saved)).isEqualTo(installerBytes);
    }

    @Test
    void stopsAndLeavesNothingWhenTheDownloadIsCancelled() throws Exception {
        URI download = stubServer.answering(INSTALLER, new StubAnswer(200, installerBytes));
        ReleaseInstaller installer =
                new ReleaseInstaller("HomeApp-1.4.0.msi", download, installerBytes.length, sha256Of(installerBytes));
        CancellableProgress cancellableProgress = new CancellableProgress(percents::add);
        cancellableProgress.cancel();

        assertThatThrownBy(() -> installerDownload().download(installer, cancellableProgress))
                .isInstanceOf(DownloadCancelledException.class);
        assertThat(percents).isEmpty();
        try (var leftovers = Files.list(updatesFolder)) {
            assertThat(leftovers).isEmpty();
        }
    }

    @Test
    void keepsOnlyTheInstallerOfTheRunningVersionOnceItStartedAndRemovesOlderOnesAndUnfinishedDownloads()
            throws IOException {
        for (String name : List.of(
                "HomeApp-1.5.0.msi",
                "HomeApp-1.6.0.msi",
                "HomeApp-1.7.0.msi",
                "HomeApp-1.8.0.msi.part",
                "install-update.cmd",
                "notes.txt")) {
            Files.writeString(updatesFolder.resolve(name), name);
        }

        installerDownload().removeInstallersOlderThan(new AppVersion(1, 7, 0));

        try (var left = Files.list(updatesFolder)) {
            assertThat(left.map(file -> file.getFileName().toString()))
                    .containsExactlyInAnyOrder("HomeApp-1.7.0.msi", "install-update.cmd", "notes.txt");
        }
    }

    @Test
    void keepsADownloadedNewerInstallerThatWasNotInstalledYet() throws IOException {
        for (String name : List.of("HomeApp-1.6.0.msi", "HomeApp-1.7.0.msi", "HomeApp-1.8.0.msi")) {
            Files.writeString(updatesFolder.resolve(name), name);
        }

        installerDownload().removeInstallersOlderThan(new AppVersion(1, 7, 0));

        try (var left = Files.list(updatesFolder)) {
            assertThat(left.map(file -> file.getFileName().toString()))
                    .containsExactlyInAnyOrder("HomeApp-1.7.0.msi", "HomeApp-1.8.0.msi");
        }
    }

    @Test
    void removesOlderInstallersEvenWhenTheRunningVersionWasInstalledByHand() throws IOException {
        for (String name : List.of("HomeApp-1.5.0.msi", "HomeApp-1.6.0.msi")) {
            Files.writeString(updatesFolder.resolve(name), name);
        }

        installerDownload().removeInstallersOlderThan(new AppVersion(1, 7, 0));

        try (var left = Files.list(updatesFolder)) {
            assertThat(left).isEmpty();
        }
    }

    @Test
    void keepsTheInstallerOfTheVersionBeforeTheInstalledOneToGoBackTo() throws IOException {
        for (String name : List.of("HomeApp-1.6.0.msi", "HomeApp-1.7.0.msi")) {
            Files.writeString(updatesFolder.resolve(name), name);
        }

        Optional<SavedInstaller> previous = installerDownload().installerBefore(new AppVersion(1, 7, 0));

        assertThat(previous).hasValueSatisfying(installer -> {
            assertThat(installer.version()).isEqualTo(new AppVersion(1, 6, 0));
            assertThat(installer.file()).isEqualTo(updatesFolder.resolve("HomeApp-1.6.0.msi"));
        });
        assertThat(installerDownload().installerBefore(new AppVersion(1, 6, 0))).isEmpty();
    }

    @Test
    void findsTheKeptInstallerOfTheInstalledVersionToComeBackToWhenAnUpdateBreaks() throws IOException {
        for (String name : List.of("HomeApp-1.6.0.msi", "HomeApp-1.7.0.msi")) {
            Files.writeString(updatesFolder.resolve(name), name);
        }

        Optional<Path> kept = installerDownload().installerOf(new AppVersion(1, 6, 0));

        assertThat(kept).contains(updatesFolder.resolve("HomeApp-1.6.0.msi"));
        assertThat(installerDownload().installerOf(new AppVersion(1, 5, 0))).isEmpty();
    }

    @Test
    void removesNothingWhenNoUpdateWasEverDownloaded() {
        InstallerDownload installerDownload =
                new InstallerDownload(HttpClient.newHttpClient(), updatesFolder.resolve("updates"));

        installerDownload.removeInstallersOlderThan(new AppVersion(1, 4, 0));

        assertThat(updatesFolder.resolve("updates")).doesNotExist();
        assertThat(installerDownload.installerBefore(new AppVersion(1, 4, 0))).isEmpty();
        assertThat(installerDownload.installerOf(new AppVersion(1, 4, 0))).isEmpty();
    }

    @Test
    void tellsWhenTheInstallerIsGone() throws NoSuchAlgorithmException {
        URI download = stubServer
                .answering("/elsewhere", new StubAnswer(200, new byte[0]))
                .resolve(INSTALLER);
        ReleaseInstaller installer =
                new ReleaseInstaller("HomeApp-1.4.0.msi", download, installerBytes.length, sha256Of(installerBytes));

        assertThatThrownBy(() -> installerDownload().download(installer, percents::add))
                .isInstanceOf(UpdateFailedException.class);
    }
}
