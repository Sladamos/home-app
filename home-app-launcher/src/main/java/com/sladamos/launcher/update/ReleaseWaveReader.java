package com.sladamos.launcher.update;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Reads {@code wait-days} from {@code config/updates.properties}; a computer without it waits two days. */
public class ReleaseWaveReader {

    private static final Logger log = LoggerFactory.getLogger(ReleaseWaveReader.class);
    private static final String SETTINGS_FILE = "updates.properties";
    private static final String WAIT_DAYS = "wait-days";
    private static final Duration USUAL_WAIT = Duration.ofDays(2);

    private final Clock clock;

    public ReleaseWaveReader(Clock clock) {
        this.clock = clock;
    }

    public ReleaseWave read(Path configFolder) {
        Path settingsFile = configFolder.resolve(SETTINGS_FILE);
        Optional<String> waitDays = waitDaysIn(settingsFile);
        Duration delay = waitDays.flatMap(this::daysOf).orElse(USUAL_WAIT);
        log.info("New releases reach this computer {} days after they are published", delay.toDays());
        return new ReleaseWave(delay, clock);
    }

    private Optional<String> waitDaysIn(Path settingsFile) {
        if (!Files.isRegularFile(settingsFile)) {
            return Optional.empty();
        }
        Properties settings = new Properties();
        try (Reader reader = Files.newBufferedReader(settingsFile, StandardCharsets.UTF_8)) {
            settings.load(reader);
        } catch (IOException exception) {
            log.warn("Could not read {}", settingsFile, exception);
            return Optional.empty();
        }
        return Optional.ofNullable(settings.getProperty(WAIT_DAYS)).map(String::strip);
    }

    private Optional<Duration> daysOf(String text) {
        try {
            long days = Long.parseLong(text);
            if (days < 0) {
                log.warn("{} cannot be {}, waiting {} days", WAIT_DAYS, text, USUAL_WAIT.toDays());
                return Optional.empty();
            }
            return Optional.of(Duration.ofDays(days));
        } catch (NumberFormatException exception) {
            log.warn("{} is not a number of days: {}", WAIT_DAYS, text);
            return Optional.empty();
        }
    }
}
