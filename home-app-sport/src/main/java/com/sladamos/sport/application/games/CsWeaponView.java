package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsWeaponView",
        requiredProperties = {"weapon", "kills"})
public record CsWeaponView(
        String weapon,
        int kills) {}
