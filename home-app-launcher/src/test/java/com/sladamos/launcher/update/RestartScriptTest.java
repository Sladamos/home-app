package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class RestartScriptTest {

    @Test
    void waitsForHomeAppToCloseAndStartsItAgain() {
        String script = new RestartScript().textFor(4242, Path.of("C:/Program Files/HomeApp/HomeApp.exe"));

        assertThat(script)
                .contains("tasklist /FI \"PID eq 4242\"")
                .contains("goto wait")
                .endsWith("start \"\" \"" + Path.of("C:/Program Files/HomeApp/HomeApp.exe") + "\"\r\n")
                .doesNotContain("msiexec");
    }
}
