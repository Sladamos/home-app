package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CrashReportsTest {

    @TempDir
    private Path temporaryFolder;

    @TempDir
    private Path homeApp;

    @Test
    void shouldTakeCrashReportOfHomeAppIntoItsLogs() throws IOException {
        Files.writeString(
                temporaryFolder.resolve("hs_err_pid24596.log"),
                "EXCEPTION_ACCESS_VIOLATION\njava_command: com.sladamos.launcher.HomeAppLauncher");
        CrashReports crashReports = new CrashReports(List.of(temporaryFolder), homeApp.resolve("crashes"));

        List<CrashReport> reports = crashReports.collect();

        assertThat(reports).singleElement().satisfies(report -> {
            assertThat(report.content()).contains("EXCEPTION_ACCESS_VIOLATION");
            assertThat(report.name()).endsWith("hs_err_pid24596.log");
        });
        assertThat(homeApp.resolve("crashes/hs_err_pid24596.log")).exists();
        assertThat(temporaryFolder.resolve("hs_err_pid24596.log")).doesNotExist();
        assertThat(crashReports.collect()).isEmpty();
    }

    @Test
    void shouldLeaveCrashReportsOfOtherApplications() throws IOException {
        Path otherReport = temporaryFolder.resolve("hs_err_pid777.log");
        Files.writeString(otherReport, "java_command: com.intellij.idea.Main");
        CrashReports crashReports = new CrashReports(List.of(temporaryFolder), homeApp.resolve("crashes"));

        assertThat(crashReports.collect()).isEmpty();
        assertThat(otherReport).exists();
    }
}
