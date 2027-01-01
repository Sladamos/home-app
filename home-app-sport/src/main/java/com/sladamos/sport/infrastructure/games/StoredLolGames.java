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
        this.folder = gameWebProperties.directory().resolve("lol-games");
        this.objectMapper = objectMapper;
    }

    public boolean accepts(String gameId) {
        return gameId != null && GAME_ID.matcher(gameId).matches();
    }

    public Optional<JsonNode> read(String gameId) {
        Path path = folder.resolve(gameId + ".json");
        if (!accepts(gameId) || !Files.exists(path)) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readTree(Files.readString(path, StandardCharsets.UTF_8)));
        } catch (IOException | JacksonException exception) {
            return Optional.empty();
        }
    }

    public void write(String gameId, String json) {
        if (!accepts(gameId)) {
            return;
        }
        Path path = folder.resolve(gameId + ".json");
        Path written = folder.resolve(gameId + ".json.part");
        try {
            Files.createDirectories(folder);
            Files.writeString(written, json, StandardCharsets.UTF_8);
            Files.move(written, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            LOG.warn("Could not keep the League of Legends game {} on this computer", gameId, exception);
        }
    }
}
