package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UpdateScriptTest {

    private static final Path INSTALLER = Path.of("C:/Users/Michał Ś/AppData/Local/HomeApp/updates/HomeApp-1.4.0.msi");
    private static final Path KEPT_INSTALLER =
            Path.of("C:/Users/Michał Ś/AppData/Local/HomeApp/updates/HomeApp-1.3.0.msi");
    private static final Path APPLICATION = Path.of("C:/Program Files/HomeApp/HomeApp.exe");
    private static final HomeAppProcess PROCESS = new HomeAppProcess(4242, "HomeApp.exe");
    private static final String MSIEXEC = "\"%SystemRoot%\\System32\\msiexec.exe\"";
    private static final String NEXT_SIGN_IN = "\"HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\RunOnce\"";

    private final UpdateScript updateScript = new UpdateScript();

    @Test
    void asksWindowsToFinishTheUpdateAtTheNextSignInBeforeAnythingElse() {
        String script = scriptFor(Optional.of(KEPT_INSTALLER));

        assertThat(script.lines())
                .containsSubsequence(
                        "chcp 65001 >nul",
                        "\"%SystemRoot%\\System32\\reg.exe\" add " + NEXT_SIGN_IN
                                + " /v HomeAppUpdate /t REG_SZ /d \"cmd.exe /c \\\"%~f0\\\"\" /f >nul",
                        ":wait");
    }

    @Test
    void waitsOnlyForThisHomeAppAndNotForAnotherProgramThatGotItsNumber() {
        String script = scriptFor(Optional.of(KEPT_INSTALLER));

        assertThat(script.lines())
                .containsSubsequence(
                        ":wait",
                        "tasklist /FI \"PID eq 4242\" /FI \"IMAGENAME eq HomeApp.exe\" /NH | find \"4242\" >nul",
                        "  goto wait");
    }

    @Test
    void installsWithALogInTheUpdatesFolderAndChecksTheFilesBeforeStartingHomeApp() {
        String script = scriptFor(Optional.of(KEPT_INSTALLER));

        assertThat(script.lines())
                .containsSubsequence(
                        MSIEXEC + " /i \"" + INSTALLER + "\" /passive /norestart /l*v \"%~dp0install-update.log\"",
                        "set result=%errorlevel%",
                        "call :check",
                        ">\"%~dp0update-result.txt\" echo installed",
                        "\"%SystemRoot%\\System32\\reg.exe\" delete " + NEXT_SIGN_IN
                                + " /v HomeAppUpdate /f >nul 2>nul",
                        "start \"\" \"" + APPLICATION + "\"");
        Path homeAppFolder = APPLICATION.getParent();
        Path appFolder = homeAppFolder.resolve("app");
        Path javaLibrary = homeAppFolder.resolve("runtime").resolve("bin").resolve("java.dll");
        assertThat(script.lines())
                .contains(
                        "if not exist \"" + appFolder.resolve("HomeApp.cfg") + "\" exit /b 1",
                        "if not exist \"" + appFolder + "\\*.jar\" exit /b 1",
                        "if not exist \"" + appFolder.resolve("lib") + "\\*.jar\" exit /b 1",
                        "if not exist \"" + javaLibrary + "\" exit /b 1");
    }

    @Test
    void triesOnceMoreAndThenGoesBackToTheKeptInstallerOfTheVersionThatWorked() {
        String script = scriptFor(Optional.of(KEPT_INSTALLER));

        assertThat(script.lines())
                .containsSubsequence(
                        ":retry",
                        "if %attempt% lss 2 (",
                        "  goto install",
                        ">\"%~dp0update-result.txt\" echo failed %result%",
                        MSIEXEC + " /i \"" + KEPT_INSTALLER + "\" /passive /norestart /l*v \"%~dp0install-back.log\"",
                        "call :check",
                        "if errorlevel 1 goto start");
    }

    @Test
    void withoutAKeptInstallerLeavesTheUpdateForTheNextSignIn() {
        String script = scriptFor(Optional.empty());

        assertThat(script.lines())
                .containsSubsequence(">\"%~dp0update-result.txt\" echo failed %result%", "goto start", ":cancelled")
                .noneMatch(line -> line.contains("install-back.log"));
    }

    @Test
    void doesNotRepeatAnInstallationThatSomeoneCancelled() {
        String script = scriptFor(Optional.of(KEPT_INSTALLER));

        assertThat(script.lines())
                .containsSubsequence(
                        "set result=%errorlevel%",
                        "if \"%result%\"==\"1602\" goto cancelled",
                        ":cancelled",
                        ">\"%~dp0update-result.txt\" echo cancelled",
                        ":done");
    }

    @Test
    void usesWindowsLineEnds() {
        String script = scriptFor(Optional.of(KEPT_INSTALLER));

        assertThat(script).contains("\r\n").endsWith("\r\n");
    }

    private String scriptFor(Optional<Path> keptInstaller) {
        UpdateInstallers installers = new UpdateInstallers(INSTALLER, keptInstaller);
        return updateScript.textFor(new UpdateHandover(PROCESS, installers, APPLICATION));
    }
}
