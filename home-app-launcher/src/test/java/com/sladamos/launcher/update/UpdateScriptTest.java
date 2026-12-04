package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class UpdateScriptTest {

    private final UpdateScript updateScript = new UpdateScript();

    @Test
    void waitsForHomeAppToCloseThenInstallsAndStartsTheNewVersion() {
        Path installer = Path.of("C:/Users/Michał/AppData/Local/HomeApp/updates/HomeApp-1.4.0.msi");
        Path application = Path.of("C:/Users/Michał/AppData/Local/Programs/HomeApp/HomeApp.exe");

        String script = updateScript.textFor(new UpdateHandover(4242, installer, application));

        assertThat(script.lines())
                .containsSubsequence(
                        "chcp 65001 >nul",
                        "tasklist /FI \"PID eq 4242\" /NH | find \"4242\" >nul",
                        "  goto wait",
                        "msiexec /i \"" + installer + "\" /passive /norestart",
                        "start \"\" \"" + application + "\"");
        assertThat(script).contains("\r\n").endsWith("\r\n");
    }
}
