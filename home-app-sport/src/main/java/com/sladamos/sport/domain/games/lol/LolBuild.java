package com.sladamos.sport.domain.games.lol;

import java.util.List;
import java.util.Optional;

public record LolBuild(List<Integer> items, Optional<Integer> boots, int games, double winShare) {

    public LolBuild {
        items = items == null ? List.of() : List.copyOf(items);
        boots = boots == null ? Optional.empty() : boots;
    }
}
