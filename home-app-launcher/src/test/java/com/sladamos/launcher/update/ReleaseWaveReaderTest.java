package com.sladamos.launcher.update;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ReleaseWaveReaderTest {

    private static final Duration TWO_DAYS = Duration.ofDays(2);

    private final ReleaseWaveReader releaseWaveReader = new ReleaseWaveReader(Clock.systemUTC());

    @TempDir
    private Path configFolder;

    private Duration waitWith(String settings) throws IOException {
        Files.writeString(configFolder.resolve("updates.properties"), settings);
        return releaseWaveReader.read(configFolder).delay();
    }

    @Test
    void waitsTwoDaysOnAComputerWithoutTheEntry() {
        Duration delay = releaseWaveReader.read(configFolder).delay();

        assertThat(delay).isEqualTo(TWO_DAYS);
    }

    @Test
    void waitsTwoDaysWhenTheConfigFolderIsMissing() {
        Duration delay = releaseWaveReader.read(configFolder.resolve("missing")).delay();

        assertThat(delay).isEqualTo(TWO_DAYS);
    }

    @Test
    void takesNewReleasesAtOnceOnTheComputerThatAsksForIt() throws IOException {
        assertThat(waitWith("wait-days=0\n")).isEqualTo(Duration.ZERO);
    }

    @Test
    void readsAnotherNumberOfDays() throws IOException {
        assertThat(waitWith("# HomeApp\nwait-days = 5\n")).isEqualTo(Duration.ofDays(5));
    }

    @Test
    void waitsTwoDaysWhenTheEntryIsNotANumberOfDays() throws IOException {
        assertThat(waitWith("wait-days=soon\n")).isEqualTo(TWO_DAYS);
        assertThat(waitWith("wait-days=-1\n")).isEqualTo(TWO_DAYS);
        assertThat(waitWith("other=0\n")).isEqualTo(TWO_DAYS);
    }
}
