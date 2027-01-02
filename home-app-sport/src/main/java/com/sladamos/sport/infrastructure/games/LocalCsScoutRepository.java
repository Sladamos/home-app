package com.sladamos.sport.infrastructure.games;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.games.cs.CsHabit;
import com.sladamos.sport.domain.games.cs.CsHabitReadings;
import com.sladamos.sport.domain.games.cs.CsScoutRepository;
import com.sladamos.sport.domain.games.cs.CsScoutedPlayer;
import com.sladamos.sport.domain.games.cs.SteamId;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Repository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Repository
public class LocalCsScoutRepository implements CsScoutRepository {

    private static final String UNAVAILABLE = "sport.games.historyUnavailable";
    private static final int SEEDS_KEPT = 2000;

    private final Path file;
    private final ObjectMapper objectMapper;

    public LocalCsScoutRepository(GameWebProperties gameWebProperties, ObjectMapper objectMapper) {
        this.file = gameWebProperties.directory().resolve("cs-scouting.json");
        this.objectMapper = objectMapper;
    }

    @Override
    public synchronized List<SteamId> seeds() {
        return document().seeds().stream().flatMap(this::steamIdOf).toList();
    }

    @Override
    public synchronized void seed(List<SteamId> players) {
        CsScoutingDocument current = document();
        Set<String> seeds = new LinkedHashSet<>(current.seeds());
        players.forEach(player -> seeds.add(player.value()));
        List<String> kept =
                seeds.stream().skip(Math.max(0, seeds.size() - SEEDS_KEPT)).toList();
        if (!kept.equals(current.seeds())) {
            write(new CsScoutingDocument(kept, current.scouted()));
        }
    }

    @Override
    public synchronized List<CsScoutedPlayer> scouted() {
        return document().scouted().stream().flatMap(this::playerOf).toList();
    }

    @Override
    public synchronized void keep(CsScoutedPlayer player) {
        CsScoutingDocument current = document();
        List<CsScoutedDocument> scouted = Stream.concat(
                        current.scouted().stream().filter(known -> !known.steamId()
                                .equals(player.steamId().value())),
                        Stream.of(documentOf(player)))
                .toList();
        write(new CsScoutingDocument(current.seeds(), scouted));
    }

    private CsScoutedDocument documentOf(CsScoutedPlayer player) {
        Map<String, Double> habits = player.habits().values().entrySet().stream()
                .collect(Collectors.toMap(entry -> entry.getKey().name(), Map.Entry::getValue));
        return new CsScoutedDocument(
                player.steamId().value(),
                player.faceitLevel().orElse(null),
                habits,
                player.teammates().stream().map(SteamId::value).toList(),
                player.readAt());
    }

    private Stream<CsScoutedPlayer> playerOf(CsScoutedDocument document) {
        Optional<SteamId> steamId = steamIdOf(document.steamId()).findFirst();
        if (steamId.isEmpty() || document.readAt() == null) {
            return Stream.empty();
        }
        Map<CsHabit, Double> habits = new EnumMap<>(CsHabit.class);
        if (document.habits() != null) {
            document.habits().forEach((name, value) -> Stream.of(CsHabit.values())
                    .filter(habit -> habit.name().equals(name))
                    .forEach(habit -> habits.put(habit, value)));
        }
        List<SteamId> teammates = document.teammates() == null
                ? List.of()
                : document.teammates().stream().flatMap(this::steamIdOf).toList();
        return Stream.of(new CsScoutedPlayer(
                steamId.get(),
                Optional.ofNullable(document.faceitLevel()),
                new CsHabitReadings(habits),
                teammates,
                document.readAt()));
    }

    private Stream<SteamId> steamIdOf(String value) {
        return value != null && value.matches("\\d{17}") ? Stream.of(new SteamId(value)) : Stream.empty();
    }

    private CsScoutingDocument document() {
        if (!Files.exists(file)) {
            return new CsScoutingDocument(List.of(), List.of());
        }
        try {
            return objectMapper.readValue(Files.readString(file, StandardCharsets.UTF_8), CsScoutingDocument.class);
        } catch (IOException | JacksonException exception) {
            return new CsScoutingDocument(List.of(), List.of());
        }
    }

    private void write(CsScoutingDocument document) {
        Path part = file.resolveSibling(file.getFileName() + ".part");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(part, objectMapper.writeValueAsString(document), StandardCharsets.UTF_8);
            Files.move(part, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException | JacksonException exception) {
            throw new SportServiceUnavailableException(UNAVAILABLE, exception);
        }
    }
}
