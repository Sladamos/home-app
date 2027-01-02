package com.sladamos.sport.domain.games.cs;

import java.util.Comparator;
import java.util.List;

public record CsLifetime(
        int kills,
        int deaths,
        int headshotKills,
        int wins,
        int rounds,
        int mvps,
        long shotsFired,
        long shotsHit,
        long damage,
        int plantedBombs,
        int defusedBombs,
        List<CsWeaponKills> weapons) {

    public CsLifetime {
        weapons = weapons == null
                ? List.of()
                : weapons.stream()
                        .filter(weapon -> weapon.kills() > 0)
                        .sorted(Comparator.comparingInt(CsWeaponKills::kills).reversed())
                        .toList();
    }
}
