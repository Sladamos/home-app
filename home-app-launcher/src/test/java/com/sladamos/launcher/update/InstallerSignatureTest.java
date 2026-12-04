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
import java.util.HexFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

@EnabledOnOs(OS.WINDOWS)
class InstallerSignatureTest {

    private static final String HOMEAPP_SIGNER = "DDCD336027AADDD43E96FB88C154B099B268ACDD";
    private static final Path POWER_SHELL =
            Path.of(System.getenv("SystemRoot"), "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
    private static final Path SIGNED_BY_MICROSOFT = Path.of(System.getenv("SystemRoot"), "System32", "cmd.exe");

    private final InstallerSignature installerSignature = new InstallerSignature(POWER_SHELL, HOMEAPP_SIGNER);
    private final StubServer stubServer = new StubServer();

    @TempDir
    private Path updatesFolder;

    @AfterEach
    void stopServer() {
        stubServer.close();
    }

    @Test
    void refusesAFileProperlySignedBySomebodyElse() {
        assertThatThrownBy(() -> installerSignature.verify(SIGNED_BY_MICROSOFT))
                .isInstanceOf(UpdateFailedException.class)
                .hasMessageContaining("Valid");
    }

    @Test
    void refusesAnUnsignedFile() throws IOException {
        Path unsigned = Files.writeString(updatesFolder.resolve("HomeApp-1.4.0.msi"), "not an installer");

        assertThatThrownBy(() -> installerSignature.verify(unsigned))
                .isInstanceOf(UpdateFailedException.class)
                .hasMessageContaining("HomeApp-1.4.0.msi is not signed by HomeApp");
    }

    @Test
    void deletesADownloadedInstallerThatHomeAppDidNotSign() throws IOException, NoSuchAlgorithmException {
        byte[] unsignedBytes = "published, but not signed by HomeApp".getBytes();
        URI download = stubServer.answering("/download/HomeApp-1.4.0.msi", new StubAnswer(200, unsignedBytes));
        String sha256 =
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(unsignedBytes));
        ReleaseInstaller installer = new ReleaseInstaller("HomeApp-1.4.0.msi", download, unsignedBytes.length, sha256);
        InstallerDownload installerDownload = new InstallerDownload(HttpClient.newHttpClient(), updatesFolder);
        SignedInstallerDownload signedInstallerDownload =
                new SignedInstallerDownload(installerDownload, installerSignature);

        assertThatThrownBy(() -> signedInstallerDownload.download(installer, percent -> {}))
                .isInstanceOf(UpdateFailedException.class);
        try (var leftovers = Files.list(updatesFolder)) {
            assertThat(leftovers).isEmpty();
        }
    }
}
