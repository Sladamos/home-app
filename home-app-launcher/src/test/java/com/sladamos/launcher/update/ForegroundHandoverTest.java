package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

@EnabledOnOs(OS.WINDOWS)
class ForegroundHandoverTest {

    @Test
    void asksWindowsWhetherTheInstallerMayComeToTheFront() {
        ForegroundAnswer foregroundAnswer = new ForegroundHandover().allowNextProgramToComeToFront();

        assertThat(foregroundAnswer).isNotEqualTo(ForegroundAnswer.UNAVAILABLE);
    }
}
