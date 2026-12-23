package com.sladamos.launcher.update;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/** A release reaches this HomeApp on its own only after it was out for the wait; asking for updates skips it. */
public record ReleaseWave(Duration delay, Clock clock) {

    public boolean isRipe(Instant published) {
        Instant ripe = published.plus(delay);
        return !clock.instant().isBefore(ripe);
    }
}
