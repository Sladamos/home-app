package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolRunePage(
        int primaryStyle, List<Integer> primary, int subStyle, List<Integer> sub, List<Integer> shards) {

    public LolRunePage {
        primary = primary == null ? List.of() : List.copyOf(primary);
        sub = sub == null ? List.of() : List.copyOf(sub);
        shards = shards == null ? List.of() : List.copyOf(shards);
    }
}
