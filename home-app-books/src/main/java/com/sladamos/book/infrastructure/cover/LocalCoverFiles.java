package com.sladamos.book.infrastructure.cover;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.cover.CoverVariant;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LocalCoverStorage implements CoverStorage {

    private final Path coverDirectory;

    private final CoverImageProcessor coverImageProcessor;

    public LocalCoverStorage(
            @Value("${books.covers.directory}") Path coverDirectory, CoverImageProcessor coverImageProcessor) {
        this.coverDirectory = coverDirectory;
        this.coverImageProcessor = coverImageProcessor;
    }

    @Override
    public CoverId store(byte[] image) {
        Map<CoverVariant, byte[]> variants = coverImageProcessor.scale(image);
        CoverId id = new CoverId(UUID.randomUUID());
        createCoverDirectory();
        variants.forEach((variant, bytes) -> write(fileOf(id, variant), bytes));
        return id;
    }

    @Override
    public CoverId copy(CoverId source) {
        CoverId id = new CoverId(UUID.randomUUID());
        for (CoverVariant variant : CoverVariant.values()) {
            load(source, variant).ifPresent(bytes -> write(fileOf(id, variant), bytes));
        }
        return id;
    }

    @Override
    public Optional<byte[]> load(CoverId id, CoverVariant variant) {
        Path file = fileOf(id, variant);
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
    public void remove(CoverId id) {
        for (CoverVariant variant : CoverVariant.values()) {
            try {
                Files.deleteIfExists(fileOf(id, variant));
            } catch (IOException exception) {
                throw new UncheckedIOException(exception);
            }
        }
    }

    private Path fileOf(CoverId id, CoverVariant variant) {
        return coverDirectory.resolve(id.value() + "-" + variant.name().toLowerCase(Locale.ROOT) + ".jpg");
    }

    private void createCoverDirectory() {
        try {
            Files.createDirectories(coverDirectory);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void write(Path file, byte[] bytes) {
        try {
            Files.write(file, bytes);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
