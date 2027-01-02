package com.sladamos.sport.domain.games.lol;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public record LolProGame(String id, String patch, LolProServer server, Instant playedAt, List<LolProPlayer> players) {

    public LolProGame {
        patch = patch == null ? "" : patch;
        players = players == null ? List.of() : List.copyOf(players);
    }

    public List<Integer> alliesOf(LolProPlayer player) {
        return players.stream()
                .filter(one -> one.team() == player.team() && one != player)
                .map(LolProPlayer::championId)
                .toList();
    }

    public List<Integer> enemiesOf(LolProPlayer player) {
        return players.stream()
                .filter(one -> one.team() != player.team())
                .map(LolProPlayer::championId)
                .toList();
    }

    public Optional<Integer> laneRivalOf(LolProPlayer player) {
        return players.stream()
                .filter(one -> one.team() != player.team())
                .filter(one -> !player.position().isEmpty() && one.position().equals(player.position()))
                .map(LolProPlayer::championId)
                .findFirst();
    }
}
