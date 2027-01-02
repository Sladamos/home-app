package com.sladamos.sport.domain.games.lol;

import java.util.List;
import java.util.Optional;

public record LolBuildAdvice(
        String patch,
        boolean olderPatch,
        int games,
        int rivalGames,
        List<LolBuild> builds,
        List<Integer> startItems,
        List<LolOptionalItem> defensive,
        List<LolOptionalItem> offensive,
        List<LolRuneChoice> runes,
        List<Integer> spells,
        Optional<LolSkillPlan> skills) {

    public LolBuildAdvice {
        patch = patch == null ? "" : patch;
        builds = builds == null ? List.of() : List.copyOf(builds);
        startItems = startItems == null ? List.of() : List.copyOf(startItems);
        defensive = defensive == null ? List.of() : List.copyOf(defensive);
        offensive = offensive == null ? List.of() : List.copyOf(offensive);
        runes = runes == null ? List.of() : List.copyOf(runes);
        spells = spells == null ? List.of() : List.copyOf(spells);
        skills = skills == null ? Optional.empty() : skills;
    }
}
