package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class PreviousRunCheckTest {

    @TempDir
    private Path homeApp;

    @TempDir
    private Path temporaryFolder;

    private RunMarker runMarker;
    private PreviousRunCheck previousRunCheck;
    private CleanExitMark cleanExitMark;

    @BeforeEach
    void createCheck() {
        HomeAppFolder homeAppFolder = new HomeAppFolder(homeApp);
        runMarker = new RunMarker(homeAppFolder.runMarkerFile());
        CrashReports crashReports = new CrashReports(List.of(temporaryFolder), homeAppFolder.crashFolder());
        previousRunCheck = new PreviousRunCheck(runMarker, crashReports);
        cleanExitMark = new CleanExitMark(runMarker);
    }

    @Test
    void shouldReportRunThatEndedWithoutClosingWithItsJavaCrash(CapturedOutput output) throws IOException {
        runMarker.mark("PID 24596 started 2026-12-06T16:47:19");
        Files.setLastModifiedTime(
                homeApp.resolve("instance.running"),
                FileTime.from(LocalDateTime.of(2026, 12, 6, 16, 58, 0)
                        .atZone(ZoneId.systemDefault())
                        .toInstant()));
        Files.writeString(
                temporaryFolder.resolve("hs_err_pid24596.log"),
                "EXCEPTION_ACCESS_VIOLATION in awt.dll\njava_command: com.sladamos.launcher.HomeAppLauncher");

        previousRunCheck.reportPreviousRun();

        assertThat(output)
                .contains("The previous run (PID 24596 started 2026-12-06T16:47:19) ended without closing,"
                        + " last seen alive at 2026-12-06T16:58")
                .contains("Java crashed", "EXCEPTION_ACCESS_VIOLATION in awt.dll");
        assertThat(runMarker.unfinishedRun()).hasValueSatisfying(run -> assertThat(run)
                .startsWith("PID " + ProcessHandle.current().pid()));
    }

    @Test
    void shouldStayQuietAfterRunThatClosed(CapturedOutput output) {
        previousRunCheck.reportPreviousRun();
        cleanExitMark.onApplicationEvent(null);

        previousRunCheck.reportPreviousRun();

        assertThat(output).doesNotContain("ended without closing", "Java crashed");
    }

    @Test
    void shouldLetHomeAppStartWhenTheRunCannotBeMarked(CapturedOutput output) throws IOException {
        Path fileInsteadOfFolder = Files.writeString(homeApp.resolve("not-a-folder"), "");
        RunMarker brokenMarker = new RunMarker(fileInsteadOfFolder.resolve("instance.running"));
        CrashReports crashReports = new CrashReports(List.of(temporaryFolder), homeApp.resolve("crashes"));
        PreviousRunCheck brokenCheck = new PreviousRunCheck(brokenMarker, crashReports);

        brokenCheck.onApplicationEvent(null);

        assertThat(output).contains("Could not check how the previous run ended");
    }
}
