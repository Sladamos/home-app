package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.GuestCode;
import com.sladamos.core.guest.application.HostCodeStore;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

public class HostCodeFile implements HostCodeStore {

    private static final Logger log = LoggerFactory.getLogger(HostCodeFile.class);

    private final Path file;
    private final JsonMapper jsonMapper;
    private final SecretSeal secretSeal;

    public HostCodeFile(HostCodeFolder folder, SecretSeal secretSeal) {
        this.file = folder.path().resolve("host.sealed");
        this.jsonMapper = folder.jsonMapper();
        this.secretSeal = secretSeal;
    }

    @Override
    public Optional<GuestCode> saved() {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            byte[] sealed = Files.readAllBytes(file);
            byte[] content = secretSeal.open(sealed);
            return Optional.of(jsonMapper.readValue(content, GuestCode.class));
        } catch (IOException | RuntimeException exception) {
            log.error("The code of the visited database cannot be read, own data are shown", exception);
            return Optional.empty();
        }
    }

    @Override
    public void save(GuestCode code) {
        try {
            byte[] content = jsonMapper.writeValueAsBytes(code);
            byte[] sealed = secretSeal.seal(content);
            Files.createDirectories(file.getParent());
            Files.write(file, sealed);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Cannot write the code of the visited database", exception);
        }
    }

    @Override
    public void forget() {
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
