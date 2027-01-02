package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.lol.LolLadder;
import com.sladamos.sport.domain.games.lol.LolPendingGame;
import com.sladamos.sport.domain.games.lol.LolProProgress;
import com.sladamos.sport.domain.games.lol.LolProProgressRepository;
import com.sladamos.sport.domain.games.lol.LolProServer;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Repository
public class LocalLolProProgressRepository implements LolProProgressRepository {

    private static final String UNAVAILABLE = "sport.games.historyUnavailable";

    private final Path file;
    private final Path laddersFile;
    private final ObjectMapper objectMapper;
    private List<LolLadder> savedLadders;

    public LocalLolProProgressRepository(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.file = gameWebProperties.directory().resolve("lol-pro-progress.json");
        this.laddersFile = gameWebProperties.directory().resolve("lol-pro-ladders.json");
        this.objectMapper = objectMapper;
    }

    @Override
    public synchronized LolProProgress progress() {
        if (!Files.exists(file)) {
            return new LolProProgress(ladders(), List.of(), 0);
        }
        try {
            LolProProgressDocument document = objectMapper.readValue(
                    Files.readString(file, StandardCharsets.UTF_8), LolProProgressDocument.class);
            return new LolProProgress(
                    ladders(),
                    document.pending() == null
                            ? List.of()
                            : document.pending().stream()
                                    .map(pending -> new LolPendingGame(
                                            LolProServer.valueOf(pending.server()), pending.gameId()))
                                    .toList(),
                    document.playersRead());
        } catch (IOException | JacksonException | IllegalArgumentException | NullPointerException exception) {
            return new LolProProgress(ladders(), List.of(), 0);
        }
    }

    @Override
    public synchronized void save(LolProProgress progress) {
        if (!progress.ladders().equals(ladders())) {
            LolProProgressDocument ladders = new LolProProgressDocument(
                    progress.ladders().stream()
                            .map(ladder -> new LolProProgressDocument.LadderDocument(
                                    ladder.server().name(), ladder.puuids(), ladder.readAt()))
                            .toList(),
                    List.of(),
                    0);
            write(new Written(laddersFile, objectMapper.writeValueAsString(ladders)));
            savedLadders = progress.ladders();
        }
        LolProProgressDocument document = new LolProProgressDocument(
                List.of(),
                progress.pending().stream()
                        .map(pending -> new LolProProgressDocument.PendingDocument(
                                pending.server().name(), pending.gameId()))
                        .toList(),
                progress.playersRead());
        write(new Written(file, objectMapper.writeValueAsString(document)));
    }

    private List<LolLadder> ladders() {
        if (savedLadders != null) {
            return savedLadders;
        }
        savedLadders = List.of();
        if (Files.exists(laddersFile)) {
            try {
                LolProProgressDocument document = objectMapper.readValue(
                        Files.readString(laddersFile, StandardCharsets.UTF_8), LolProProgressDocument.class);
                savedLadders = document.ladders() == null
                        ? List.of()
                        : document.ladders().stream()
                                .map(ladder -> new LolLadder(
                                        LolProServer.valueOf(ladder.server()), ladder.puuids(), ladder.readAt()))
                                .toList();
            } catch (IOException | JacksonException | IllegalArgumentException | NullPointerException exception) {
                savedLadders = List.of();
            }
        }
        return savedLadders;
    }

    private void write(Written written) {
        Path part = written.file().resolveSibling(written.file().getFileName() + ".part");
        try {
            Files.createDirectories(written.file().getParent());
            Files.writeString(part, written.text(), StandardCharsets.UTF_8);
            Files.move(part, written.file(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }

    private record Written(Path file, String text) {}
}
