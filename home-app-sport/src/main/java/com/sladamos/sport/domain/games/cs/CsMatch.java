package com.sladamos.sport.domain.games.cs;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record CsMatch(
        String id,
        Instant finishedAt,
        CsSource source,
        String map,
        Optional<Integer> rank,
        Map<Integer, Integer> teamScores,
        List<CsMatchPlayer> players) {

    public CsMatch {
        rank = rank == null ? Optional.empty() : rank;
        teamScores = teamScores == null ? Map.of() : Map.copyOf(teamScores);
        players = players == null ? List.of() : List.copyOf(players);
    }

    public Optional<CsMatchPlayer> playerOf(SteamId steamId) {
        return players.stream()
                .filter(player -> player.steamId().equals(steamId))
                .findFirst();
    }

    public int scoreOf(int team) {
        return teamScores.getOrDefault(team, 0);
    }

    public int scoreAgainst(int team) {
        return teamScores.entrySet().stream()
                .filter(score -> score.getKey() != team)
                .mapToInt(Map.Entry::getValue)
                .max()
                .orElse(0);
    }

    public CsOutcome outcomeOf(int team) {
        int own = scoreOf(team);
        int other = scoreAgainst(team);
        return own > other ? CsOutcome.WIN : own < other ? CsOutcome.LOSS : CsOutcome.TIE;
    }
}
