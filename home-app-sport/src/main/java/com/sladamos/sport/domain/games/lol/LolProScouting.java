package com.sladamos.sport.domain.games.lol;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public record LolProScouting(LolProProgress progress, Instant now) {

    private static final Duration LADDER_FRESH_FOR = Duration.ofDays(7);
    private static final List<LolProServer> SERVERS = List.of(LolProServer.values());

    public LolProStep next() {
        Optional<LolProServer> stale = SERVERS.stream()
                .filter(server -> ladderOf(server)
                        .map(ladder -> ladder.readAt().isBefore(now.minus(LADDER_FRESH_FOR)))
                        .orElse(true))
                .findFirst();
        if (stale.isPresent()) {
            return new LolProStep(LolProStepKind.READ_LADDER, stale.get(), "");
        }
        if (!progress.pending().isEmpty()) {
            LolPendingGame pending = progress.pending().getFirst();
            return new LolProStep(LolProStepKind.READ_GAME, pending.server(), pending.gameId());
        }
        int turn = progress.playersRead();
        LolProServer server = SERVERS.get(turn % SERVERS.size());
        List<String> puuids = ladderOf(server).map(LolLadder::puuids).orElse(List.of());
        if (puuids.isEmpty()) {
            return new LolProStep(LolProStepKind.READ_LADDER, server, "");
        }
        return new LolProStep(LolProStepKind.READ_PLAYER, server, puuids.get((turn / SERVERS.size()) % puuids.size()));
    }

    private Optional<LolLadder> ladderOf(LolProServer server) {
        return progress.ladders().stream()
                .filter(ladder -> ladder.server() == server)
                .findFirst();
    }
}
