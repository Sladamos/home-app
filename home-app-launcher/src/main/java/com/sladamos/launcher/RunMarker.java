package com.sladamos.launcher;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.Optional;

public class RunMarker {

    private final Path markerFile;

    public RunMarker(Path markerFile) {
        this.markerFile = markerFile;
    }

    public Optional<String> unfinishedRun() {
        if (Files.notExists(markerFile)) {
            return Optional.empty();
        }
        try {
            String run = Files.readString(markerFile, StandardCharsets.UTF_8);
            return Optional.of(run.strip());
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public void mark(String run) {
        try {
            Files.createDirectories(markerFile.getParent());
            Files.writeString(markerFile, run, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public Optional<FileTime> lastSeenAlive() {
        if (Files.notExists(markerFile)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.getLastModifiedTime(markerFile));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public void stillAlive() {
        if (Files.notExists(markerFile)) {
            return;
        }
        try {
            Files.setLastModifiedTime(markerFile, FileTime.from(Instant.now()));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public void clear() {
        try {
            Files.deleteIfExists(markerFile);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
