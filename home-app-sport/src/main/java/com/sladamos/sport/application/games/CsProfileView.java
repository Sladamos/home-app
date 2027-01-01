package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsProfileView",
        requiredProperties = {"steamId", "name", "avatar", "hours", "hoursTwoWeeks"})
public record CsProfileView(
        String steamId,
        String name,
        String avatar,
        double hours,
        double hoursTwoWeeks) {}
