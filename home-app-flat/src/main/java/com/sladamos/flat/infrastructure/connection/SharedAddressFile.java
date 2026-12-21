package com.sladamos.flat.infrastructure.connection;

import com.sladamos.flat.application.sharing.SharedAddressStore;
import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class SharedAddressFile implements SharedAddressStore {

    private static final Logger log = LoggerFactory.getLogger(SharedAddressFile.class);

    private final Path file;
    private final JsonMapper jsonMapper;

    public SharedAddressFile(@Value("${flat.sharing.directory}") Path folder, JsonMapper jsonMapper) {
        this.file = folder.resolve("connection.json");
        this.jsonMapper = jsonMapper;
    }

    @Override
    public Optional<SharedDatabaseAddress> saved() {
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            byte[] content = Files.readAllBytes(file);
            return Optional.of(jsonMapper.readValue(content, SharedDatabaseAddress.class));
        } catch (IOException | JacksonException exception) {
            log.error("The address of the shared flats cannot be read, own flats are shown", exception);
            return Optional.empty();
        }
    }

    @Override
    public void save(SharedDatabaseAddress address) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, jsonMapper.writeValueAsBytes(address));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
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
