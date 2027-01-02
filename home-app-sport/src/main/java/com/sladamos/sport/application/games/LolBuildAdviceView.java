package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportLolBuildAdviceView",
        requiredProperties = {
            "patch",
            "olderPatch",
            "games",
            "rivalGames",
            "position",
            "you",
            "rival",
            "builds",
            "start",
            "defensive",
            "offensive",
            "runes",
            "spells",
            "skillOrder",
            "firstSkills",
            "yours"
        })
public record LolBuildAdviceView(
        String patch,
        boolean olderPatch,
        int games,
        int rivalGames,
        String position,
        LolPickView you,
        LolPickView rival,
        List<LolBuildView> builds,
        List<LolItemView> start,
        List<LolOptionalItemView> defensive,
        List<LolOptionalItemView> offensive,
        List<LolRunePageView> runes,
        List<LolRuneView> spells,
        List<String> skillOrder,
        List<String> firstSkills,
        LolBuildCheckView yours) {

    public LolBuildAdviceView {
        builds = builds == null ? List.of() : List.copyOf(builds);
        start = start == null ? List.of() : List.copyOf(start);
        defensive = defensive == null ? List.of() : List.copyOf(defensive);
        offensive = offensive == null ? List.of() : List.copyOf(offensive);
        runes = runes == null ? List.of() : List.copyOf(runes);
        spells = spells == null ? List.of() : List.copyOf(spells);
        skillOrder = skillOrder == null ? List.of() : List.copyOf(skillOrder);
        firstSkills = firstSkills == null ? List.of() : List.copyOf(firstSkills);
    }
}
