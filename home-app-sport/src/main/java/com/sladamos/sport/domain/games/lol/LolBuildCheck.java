package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolBuildCheck(List<LolCheckedItem> items, List<LolOptionalItem> missed) {

    public LolBuildCheck {
        items = items == null ? List.of() : List.copyOf(items);
        missed = missed == null ? List.of() : List.copyOf(missed);
    }
}
