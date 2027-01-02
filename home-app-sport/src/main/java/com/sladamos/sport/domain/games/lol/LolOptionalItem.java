package com.sladamos.sport.domain.games.lol;

import java.util.Optional;

public record LolOptionalItem(int item, double share, boolean fits, Optional<Integer> against, double againstShare) {

    public LolOptionalItem {
        against = against == null ? Optional.empty() : against;
    }
}
