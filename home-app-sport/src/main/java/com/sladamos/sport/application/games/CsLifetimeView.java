package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsLifetimeView",
        requiredProperties = {
            "kills",
            "deaths",
            "headshotKills",
            "wins",
            "rounds",
            "mvps",
            "shotsFired",
            "shotsHit",
            "damage",
            "plantedBombs",
            "defusedBombs"
        })
public record CsLifetimeView(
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
        int defusedBombs) {}
