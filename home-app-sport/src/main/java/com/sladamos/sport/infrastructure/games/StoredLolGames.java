package com.sladamos.sport.infrastructure.games;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class StoredLolGames {

    private static final Logger LOG = LoggerFactory.getLogger(StoredLolGames.class);
    private static final Pattern GAME_ID = Pattern.compile("[A-Z0-9]{2,6}_\\d{1,16}");

    private final Path folder;
    private final ObjectMapper objectMapper;

    public StoredLolGames(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.folder = gameWebProperties
                .directory()
                .resolve("lol-games")
                .toAbsolutePath()
                .normalize();
        this.objectMapper = objectMapper;
    }

    public boolean accepts(String gameId) {
        return gameId != null && GAME_ID.matcher(gameId).matches();
    }

    public Optional<JsonNode> read(String gameId) {
        Optional<Path> path = fileOf(gameId, ".json").filter(Files::exists);
        if (path.isEmpty()) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readTree(Files.readString(path.get(), StandardCharsets.UTF_8)));
        } catch (IOException | JacksonException exception) {
            return Optional.empty();
        }
    }

    public void write(String gameId, String json) {
        Optional<Path> path = fileOf(gameId, ".json");
        Optional<Path> written = fileOf(gameId, ".json.part");
        if (path.isEmpty() || written.isEmpty()) {
            return;
        }
        try {
            Files.createDirectories(folder);
            Files.writeString(written.get(), json, StandardCharsets.UTF_8);
            Files.move(written.get(), path.get(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            LOG.warn("Could not keep the League of Legends game {} on this computer", gameId, exception);
        }
    }

    private Optional<Path> fileOf(String gameId, String extension) {
        if (!accepts(gameId)) {
            return Optional.empty();
        }
        Path file = folder.resolve(gameId + extension).normalize();
        return file.startsWith(folder) ? Optional.of(file) : Optional.empty();
    }
}
