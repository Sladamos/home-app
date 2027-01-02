package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolPickedChampion(int championId, List<Integer> spells) {

    public LolPickedChampion {
        spells = spells == null ? List.of() : List.copyOf(spells);
    }
}
