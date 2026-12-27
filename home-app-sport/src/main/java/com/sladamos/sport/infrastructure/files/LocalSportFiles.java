package com.sladamos.sport.infrastructure.files;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "sport", name = "files.storage", havingValue = "local", matchIfMissing = true)
public class LocalSportFiles implements SportFiles {

    private static final String UNAVAILABLE = "sport.track.storage";

    private final Path folder;

    public LocalSportFiles(@Value("${sport.files.directory}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void write(String name, byte[] content) {
        Path path = folder.resolve(name);
        Path written = folder.resolve(name + ".part");
        try {
            Files.createDirectories(path.getParent());
            Files.write(written, content);
            Files.move(written, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }

    @Override
    public Optional<byte[]> read(String name) {
        Path path = folder.resolve(name);
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(path));
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }

    @Override
    public void delete(String name) {
        Path path = folder.resolve(name);
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }
}
