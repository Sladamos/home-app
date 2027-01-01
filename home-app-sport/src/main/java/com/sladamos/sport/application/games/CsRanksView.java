package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsRanksView",
        requiredProperties = {"premier", "premierBest", "faceitLevel", "faceitElo", "skills"})
public record CsRanksView(
        Integer premier,
        Integer premierBest,
        Integer faceitLevel,
        Integer faceitElo,
        CsSkillsView skills) {}
