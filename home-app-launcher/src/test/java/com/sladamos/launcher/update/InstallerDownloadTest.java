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
