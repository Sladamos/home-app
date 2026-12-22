package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LastInstallationTest {

    @TempDir
    private Path updatesFolder;

    @Test
    void tellsOnceThatTheUpdaterHadToStayOnTheWorkingVersion() throws IOException {
        Files.writeString(updatesFolder.resolve("update-result.txt"), "failed 1620 \r\n");
        LastInstallation lastInstallation = new LastInstallation(updatesFolder);

        assertThat(lastInstallation.outcome()).isEqualTo(InstallationOutcome.FAILED);
        assertThat(lastInstallation.outcome()).isEqualTo(InstallationOutcome.NONE);
    }

    @Test
    void tellsThatSomeoneCancelledTheUpdate() throws IOException {
        Files.writeString(updatesFolder.resolve("update-result.txt"), "cancelled \r\n");

        assertThat(new LastInstallation(updatesFolder).outcome()).isEqualTo(InstallationOutcome.CANCELLED);
    }

    @Test
    void tellsAboutAFinishedUpdate() throws IOException {
        Files.writeString(updatesFolder.resolve("update-result.txt"), "installed \r\n");

        assertThat(new LastInstallation(updatesFolder).outcome()).isEqualTo(InstallationOutcome.INSTALLED);
        assertThat(updatesFolder.resolve("update-result.txt")).doesNotExist();
    }

    @Test
    void saysNothingWithoutAnUpdateOrWithAnUnknownResult() throws IOException {
        assertThat(new LastInstallation(updatesFolder.resolve("never")).outcome())
                .isEqualTo(InstallationOutcome.NONE);

        Files.writeString(updatesFolder.resolve("update-result.txt"), "something else");

        assertThat(new LastInstallation(updatesFolder).outcome()).isEqualTo(InstallationOutcome.NONE);
    }
}
