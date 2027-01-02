package com.sladamos.sport.domain.games.lol;

import java.util.List;

public record LolSkillPlan(List<Integer> maxOrder, List<Integer> firstLevels) {

    public LolSkillPlan {
        maxOrder = maxOrder == null ? List.of() : List.copyOf(maxOrder);
        firstLevels = firstLevels == null ? List.of() : List.copyOf(firstLevels);
    }
}
