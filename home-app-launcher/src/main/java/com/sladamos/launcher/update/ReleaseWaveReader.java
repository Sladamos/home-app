package com.sladamos.launcher.update;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;

public class ReleaseWaveReader {

    private final Clock clock;

    public ReleaseWaveReader(Clock clock) {
        this.clock = clock;
    }

    public ReleaseWave read(Path configFolder) {
        return new ReleaseWave(Duration.ZERO, clock);
    }
}
