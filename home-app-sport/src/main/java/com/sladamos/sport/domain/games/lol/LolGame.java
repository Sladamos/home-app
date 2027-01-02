package com.sladamos.sport.domain.games.lol;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record LolGame(String id, Instant playedAt, LolQueue queue, int seconds, List<LolParticipant> participants) {

    public LolGame {
        participants = participants == null ? List.of() : List.copyOf(participants);
    }

    public Optional<LolParticipant> participantOf(String puuid) {
        return participants.stream().filter(one -> one.puuid().equals(puuid)).findFirst();
    }

    public List<LolParticipant> teamOf(LolParticipant player) {
        return participants.stream().filter(one -> one.team() == player.team()).toList();
    }

    public boolean bestOfTeam(LolParticipant player) {
        return teamOf(player).stream()
                .max(Comparator.comparingDouble(
                        one -> one.line().ratio() * 10 + one.line().damage() / 1000.0))
                .map(best -> best.puuid().equals(player.puuid()))
                .orElse(false);
    }
}
