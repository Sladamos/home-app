package com.sladamos.sport.infrastructure.games;

import java.util.List;

public record LolProPlayerDocument(
        int championId,
        String position,
        int team,
        boolean win,
        List<Integer> items,
        List<Integer> startItems,
        List<Integer> spells,
        LolRunePageDocument runes,
        String skills) {}
