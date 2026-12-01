package com.sladamos.book.infrastructure.cover;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "books.covers.storage", havingValue = "local", matchIfMissing = true)
public class LocalCoverFiles implements CoverFiles {

    private final Path coverDirectory;

    public LocalCoverFiles(@Value("${books.covers.directory}") Path coverDirectory) {
        this.coverDirectory = coverDirectory;
    }

    @Override
    public void write(String name, byte[] content) {
        try {
            Path file = coverDirectory.resolve(name);
            Files.createDirectories(file.getParent());
            Files.write(file, content);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public Optional<byte[]> read(String name) {
        Path file = coverDirectory.resolve(name);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(file));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    @Override
    public void delete(String name) {
        try {
            Files.deleteIfExists(coverDirectory.resolve(name));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
