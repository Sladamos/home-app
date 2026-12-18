package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "organizer", name = "files.storage", havingValue = "local", matchIfMissing = true)
public class LocalOrganizerFiles implements OrganizerFiles {

    private static final String UNAVAILABLE = "organizer.proof.storage";

    private final Path folder;

    public LocalOrganizerFiles(@Value("${organizer.files.directory}") Path folder) {
        this.folder = folder;
    }

    @Override
    public void write(OrganizerFile file, byte[] content) {
        Path path = folder.resolve(file.name());
        try {
            Files.createDirectories(path.getParent());
            Files.write(path, content);
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    @Override
    public Optional<byte[]> read(OrganizerFile file) {
        Path path = folder.resolve(file.name());
        if (!Files.exists(path)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(path));
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    @Override
    public void delete(OrganizerFile file) {
        Path path = folder.resolve(file.name());
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }
}
