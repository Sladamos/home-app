package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.GameKey;
import com.sladamos.sport.domain.games.GameKeyRepository;
import com.sladamos.sport.domain.games.GameKeys;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import org.springframework.stereotype.Repository;

@Repository
public class LocalGameKeyRepository implements GameKeyRepository {

    private static final String UNAVAILABLE = "sport.games.keysUnavailable";

    private final Path file;

    public LocalGameKeyRepository(GameWebProperties gameWebProperties) {
        this.file = gameWebProperties.directory().resolve("keys.properties");
    }

    @Override
    public synchronized GameKeys keys() {
        if (!Files.exists(file)) {
            return new GameKeys(Map.of());
        }
        Properties written = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            written.load(reader);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
        GameKeys keys = new GameKeys(Map.of());
        for (GameKey key : GameKey.values()) {
            String value = written.getProperty(key.name());
            keys = value == null || !keys.accepts(value) ? keys : keys.with(key, value);
        }
        return keys;
    }

    @Override
    public synchronized void save(GameKeys keys) {
        Properties written = new Properties();
        Stream.of(GameKey.values())
                .forEach(key -> keys.of(key).ifPresent(value -> written.setProperty(key.name(), value)));
        Path part = file.resolveSibling("keys.properties.part");
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(part, StandardCharsets.UTF_8)) {
                written.store(writer, null);
            }
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }
}
