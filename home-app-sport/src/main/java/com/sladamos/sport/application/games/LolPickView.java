package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolPickView",
        requiredProperties = {"championId", "name", "picture"})
public record LolPickView(int championId, String name, String picture) {}
