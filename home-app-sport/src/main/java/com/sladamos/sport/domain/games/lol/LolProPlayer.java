package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolProPlayer(
        int championId,
        String position,
        int team,
        boolean win,
        List<Integer> items,
        List<Integer> startItems,
        List<Integer> spells,
        LolRunePage runes,
        String skills) {

    public LolProPlayer {
        position = position == null ? "" : position;
        items = items == null ? List.of() : List.copyOf(items);
        startItems = startItems == null ? List.of() : List.copyOf(startItems);
        spells = spells == null ? List.of() : spells.stream().sorted().toList();
        runes = runes == null ? new LolRunePage(0, List.of(), 0, List.of(), List.of()) : runes;
        skills = skills == null ? "" : skills.replaceAll("[^1-4]", "");
    }
}
