package com.sladamos.sport.domain.games.cs;

import java.time.Instant;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record CsMatches(List<CsMatch> matches, SteamId owner) {

    private static final int MATES_FROM = 2;

    public CsMatches {
        matches = matches == null
                ? List.of()
                : matches.stream()
                        .sorted(Comparator.comparing(CsMatch::finishedAt))
                        .toList();
    }

    public List<CsMatch> own() {
        return matches.stream()
                .filter(match -> match.playerOf(owner).isPresent())
                .toList();
    }

    public Map<String, Integer> rankChanges() {
        Map<CsSource, Integer> previous = new EnumMap<>(CsSource.class);
        Map<String, Integer> changes = new HashMap<>();
        for (CsMatch match : own()) {
            if (match.rank().isEmpty()) {
                continue;
            }
            int rank = match.rank().get();
            Integer before = previous.put(match.source(), rank);
            if (before != null) {
                changes.put(match.id(), rank - before);
            }
        }
        return changes;
    }

    public Optional<Integer> best(CsSource source) {
        return own().stream()
                .filter(match -> match.source() == source)
                .flatMap(match -> match.rank().stream())
                .max(Integer::compare);
    }

    public List<CsMate> mates() {
        Map<SteamId, CsMate> mates = new LinkedHashMap<>();
        for (CsMatch match : own()) {
            CsMatchPlayer me = match.playerOf(owner).orElseThrow();
            match.players().stream()
                    .filter(player ->
                            player.team() == me.team() && !player.steamId().equals(owner))
                    .forEach(player -> mates.merge(
                            player.steamId(),
                            new CsMate(player, 0, 0, 0, 0, Instant.EPOCH).together(match, me),
                            (known, fresh) -> known.together(match, me)));
        }
        return mates.values().stream()
                .filter(mate -> mate.matches() >= MATES_FROM)
                .sorted(Comparator.comparingInt(CsMate::matches).reversed())
                .toList();
    }

    public CsMultikills multikills() {
        return own().stream()
                .map(match -> match.playerOf(owner).orElseThrow().multikills())
                .reduce(new CsMultikills(0, 0, 0), CsMultikills::plus);
    }
}
