package com.sladamos.sport.infrastructure.games;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RiotPauseTest {

    private static final Instant NOW = Instant.parse("2027-01-02T12:00:00Z");

    @Test
    void waitsAsLongAsRiotSaysAndThenAsksAgain() {
        RiotPause pause = new RiotPause(Clock.fixed(NOW, ZoneOffset.UTC));
        assertThat(pause.waiting()).isFalse();

        pause.waitFor(Duration.ofSeconds(120));

        assertThat(pause.waiting()).isTrue();
        assertThat(pause.waitingAt(NOW.plusSeconds(119))).isTrue();
        assertThat(pause.waitingAt(NOW.plusSeconds(120))).isFalse();
    }

    @Test
    void keepsTheLongerWaitWhenAShorterOneComesLater() {
        RiotPause pause = new RiotPause(Clock.fixed(NOW, ZoneOffset.UTC));

        pause.waitFor(Duration.ofSeconds(120));
        pause.waitFor(Duration.ofSeconds(5));

        assertThat(pause.waitingAt(NOW.plusSeconds(60))).isTrue();
    }
}
