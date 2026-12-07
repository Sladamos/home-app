package com.sladamos.launcher.update;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VersionMemory {

    private static final Logger log = LoggerFactory.getLogger(VersionMemory.class);

    private final Path file;
    private final AppVersionReader appVersionReader = new AppVersionReader();

    public VersionMemory(Path file) {
        this.file = file;
    }

    public synchronized Optional<AppVersion> versionOf(String subject) {
        Properties remembered = remembered();
        String version = remembered.getProperty(subject, "");
        return appVersionReader.read(version);
    }

    public synchronized void remember(String subject, AppVersion version) {
        Properties remembered = remembered();
        remembered.setProperty(subject, version.text());
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                remembered.store(writer, null);
            }
        } catch (IOException exception) {
            log.warn("Could not remember {} {} in {}", subject, version.text(), file, exception);
        }
    }

    private Properties remembered() {
        Properties remembered = new Properties();
        if (!Files.isRegularFile(file)) {
            return remembered;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            remembered.load(reader);
        } catch (IOException exception) {
            log.warn("Could not read {}", file, exception);
        }
        return remembered;
    }
}
