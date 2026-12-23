package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ReleaseWaveTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    @Test
    void holdsAReleaseUntilTheWaitAfterItsPublicationIsOver() {
        ReleaseWave releaseWave = new ReleaseWave(Duration.ofDays(2), CLOCK);

        assertThat(releaseWave.isRipe(NOW.minus(Duration.ofDays(1)))).isFalse();
        assertThat(releaseWave.isRipe(NOW.minus(Duration.ofDays(2)).plusSeconds(1)))
                .isFalse();
        assertThat(releaseWave.isRipe(NOW.minus(Duration.ofDays(2)))).isTrue();
        assertThat(releaseWave.isRipe(NOW.minus(Duration.ofDays(9)))).isTrue();
    }

    @Test
    void takesAReleaseAtOnceWithoutAWait() {
        ReleaseWave releaseWave = new ReleaseWave(Duration.ZERO, CLOCK);

        assertThat(releaseWave.isRipe(NOW)).isTrue();
    }

    @Test
    void holdsAReleaseWhoseDateIsAheadOfThisComputer() {
        ReleaseWave releaseWave = new ReleaseWave(Duration.ofDays(2), CLOCK);

        assertThat(releaseWave.isRipe(NOW.plus(Duration.ofHours(5)))).isFalse();
    }
}
