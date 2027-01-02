package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.stream.Stream;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.ObjectMapper;

public class LocalGameHistory<T> {

    private static final String UNAVAILABLE = "sport.games.historyUnavailable";

    private final Path file;
    private final ObjectMapper objectMapper;
    private final JavaType listType;

    public LocalGameHistory(Path file, ObjectMapper objectMapper, Class<T> documentType) {
        this.file = file;
        this.objectMapper = objectMapper;
        this.listType = objectMapper.getTypeFactory().constructCollectionType(List.class, documentType);
    }

    public synchronized List<T> documents() {
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            return objectMapper.readValue(Files.readString(file, StandardCharsets.UTF_8), listType);
        } catch (IOException | JacksonException exception) {
            return List.of();
        }
    }

    public synchronized void add(List<T> added) {
        if (added.isEmpty()) {
            return;
        }
        List<T> all = Stream.concat(documents().stream(), added.stream()).toList();
        Path part = file.resolveSibling(file.getFileName() + ".part");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(part, objectMapper.writeValueAsString(all), StandardCharsets.UTF_8);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | JacksonException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }
}
