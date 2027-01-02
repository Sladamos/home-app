package com.sladamos.sport.domain.games.cs;

import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record CsScouting(List<SteamId> seeds, List<CsScoutedPlayer> scouted, Instant now) {

    private static final int PROS_WANTED = 100;
    private static final int PLAYERS_READ_AT_MOST = 3000;
    private static final Duration FRESH_FOR = Duration.ofDays(30);

    public CsScouting {
        seeds = seeds == null ? List.of() : List.copyOf(seeds);
        scouted = scouted == null ? List.of() : List.copyOf(scouted);
    }

    public Optional<SteamId> next() {
        Instant staleBefore = now.minus(FRESH_FOR);
        Optional<SteamId> stalePro = scouted.stream()
                .filter(CsScoutedPlayer::pro)
                .filter(player -> player.readAt().isBefore(staleBefore))
                .min(Comparator.comparing(CsScoutedPlayer::readAt))
                .map(CsScoutedPlayer::steamId);
        if (stalePro.isPresent()) {
            return stalePro;
        }
        long freshPros = scouted.stream().filter(CsScoutedPlayer::pro).count();
        if (freshPros >= PROS_WANTED || scouted.size() >= PLAYERS_READ_AT_MOST) {
            return Optional.empty();
        }
        Set<SteamId> known = scouted.stream().map(CsScoutedPlayer::steamId).collect(Collectors.toSet());
        Stream<SteamId> teammates = scouted.stream()
                .sorted(Comparator.comparingInt(
                                (CsScoutedPlayer player) -> player.faceitLevel().orElse(0))
                        .reversed())
                .flatMap(player -> player.teammates().stream());
        return Stream.concat(teammates, seeds.stream())
                .filter(candidate -> !known.contains(candidate))
                .findFirst();
    }
}
