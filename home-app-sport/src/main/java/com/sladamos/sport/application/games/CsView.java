package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportCsView",
        requiredProperties = {
            "readAt",
            "profile",
            "lifetime",
            "weapons",
            "killsPerDeathChange",
            "leetifyKnows",
            "ranks",
            "matches",
            "mates",
            "multikills",
            "habits"
        })
public record CsView(
        Instant readAt,
        CsProfileView profile,
        CsLifetimeView lifetime,
        List<CsWeaponView> weapons,
        Double killsPerDeathChange,
        boolean leetifyKnows,
        CsRanksView ranks,
        List<CsMatchView> matches,
        List<CsMateView> mates,
        CsMultikillsView multikills,
        CsHabitsView habits) {

    public CsView {
        weapons = weapons == null ? List.of() : List.copyOf(weapons);
        matches = matches == null ? List.of() : List.copyOf(matches);
        mates = mates == null ? List.of() : List.copyOf(mates);
    }
}
