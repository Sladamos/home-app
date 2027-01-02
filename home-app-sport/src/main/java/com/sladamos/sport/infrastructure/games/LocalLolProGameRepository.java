package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.lol.LolProGame;
import com.sladamos.sport.domain.games.lol.LolProGameRepository;
import com.sladamos.sport.domain.games.lol.LolProPlayer;
import com.sladamos.sport.domain.games.lol.LolProServer;
import com.sladamos.sport.domain.games.lol.LolRunePage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Repository
public class LocalLolProGameRepository implements LolProGameRepository {

    private static final String UNAVAILABLE = "sport.games.historyUnavailable";
    private static final int GAMES_KEPT = 20_000;
    private static final int PATCHES_KEPT = 2;
    private static final long PATCH_PART = 1000;

    private final Path file;
    private final ObjectMapper objectMapper;
    private List<LolProGame> games;
    private Set<String> ids;

    public LocalLolProGameRepository(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.file = gameWebProperties.directory().resolve("lol-pro-games.jsonl");
        this.objectMapper = objectMapper;
    }

    @Override
    public synchronized List<LolProGame> games() {
        return List.copyOf(loaded());
    }

    @Override
    public synchronized boolean knows(String gameId) {
        loaded();
        return ids.contains(gameId);
    }

    @Override
    public synchronized void add(LolProGame game) {
        List<LolProGame> known = loaded();
        if (ids.contains(game.id())) {
            return;
        }
        List<String> patches = Stream.concat(known.stream().map(LolProGame::patch), Stream.of(game.patch()))
                .distinct()
                .sorted(Comparator.comparingLong(this::patchNumber).reversed())
                .limit(PATCHES_KEPT)
                .toList();
        if (!patches.contains(game.patch())) {
            return;
        }
        known.add(game);
        ids.add(game.id());
        boolean dropped = known.removeIf(one -> !patches.contains(one.patch()));
        if (known.size() > GAMES_KEPT) {
            known.sort(Comparator.comparing(LolProGame::playedAt));
            known.subList(0, known.size() - GAMES_KEPT).clear();
            dropped = true;
        }
        if (dropped) {
            ids.clear();
            known.forEach(one -> ids.add(one.id()));
            rewrite(known);
        } else {
            append(game);
        }
    }

    private List<LolProGame> loaded() {
        if (games != null) {
            return games;
        }
        games = new ArrayList<>();
        ids = new HashSet<>();
        if (Files.exists(file)) {
            try (Stream<String> lines = Files.lines(file, StandardCharsets.UTF_8)) {
                lines.filter(line -> !line.isBlank()).forEach(line -> read(line));
            } catch (IOException | RuntimeException exception) {
                games.clear();
                ids.clear();
            }
        }
        return games;
    }

    private void read(String line) {
        try {
            LolProGame game = gameOf(objectMapper.readValue(line, LolProGameDocument.class));
            if (ids.add(game.id())) {
                games.add(game);
            }
        } catch (JacksonException | IllegalArgumentException | NullPointerException exception) {
            return;
        }
    }

    private void append(LolProGame game) {
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(
                    file,
                    objectMapper.writeValueAsString(documentOf(game)) + "\n",
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException | JacksonException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }

    private void rewrite(List<LolProGame> all) {
        Path part = file.resolveSibling(file.getFileName() + ".part");
        StringBuilder lines = new StringBuilder();
        all.forEach(game ->
                lines.append(objectMapper.writeValueAsString(documentOf(game))).append('\n'));
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(part, lines, StandardCharsets.UTF_8);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }

    private LolProGameDocument documentOf(LolProGame game) {
        return new LolProGameDocument(
                game.id(),
                game.patch(),
                game.server().name(),
                game.playedAt(),
                game.players().stream()
                        .map(player -> new LolProPlayerDocument(
                                player.championId(),
                                player.position(),
                                player.team(),
                                player.win(),
                                player.items(),
                                player.startItems(),
                                player.spells(),
                                new LolRunePageDocument(
                                        player.runes().primaryStyle(),
                                        player.runes().primary(),
                                        player.runes().subStyle(),
                                        player.runes().sub(),
                                        player.runes().shards()),
                                player.skills()))
                        .toList());
    }

    private LolProGame gameOf(LolProGameDocument document) {
        return new LolProGame(
                document.id(),
                document.patch(),
                LolProServer.valueOf(document.server()),
                document.playedAt(),
                document.players().stream()
                        .map(player -> new LolProPlayer(
                                player.championId(),
                                player.position(),
                                player.team(),
                                player.win(),
                                player.items(),
                                player.startItems(),
                                player.spells(),
                                player.runes() == null
                                        ? null
                                        : new LolRunePage(
                                                player.runes().primaryStyle(),
                                                player.runes().primary(),
                                                player.runes().subStyle(),
                                                player.runes().sub(),
                                                player.runes().shards()),
                                player.skills()))
                        .toList());
    }

    private long patchNumber(String patch) {
        String[] parts = patch.split("\\.");
        try {
            return parts.length < 2 ? 0 : Long.parseLong(parts[0]) * PATCH_PART + Long.parseLong(parts[1]);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }
}
