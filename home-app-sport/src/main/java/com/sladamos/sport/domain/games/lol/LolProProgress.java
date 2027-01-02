package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolProProgress(List<LolLadder> ladders, List<LolPendingGame> pending, int playersRead) {

    public LolProProgress {
        ladders = ladders == null ? List.of() : List.copyOf(ladders);
        pending = pending == null ? List.of() : List.copyOf(pending);
    }
}
