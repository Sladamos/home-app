package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolItemView",
        requiredProperties = {"id", "name", "picture"})
public record LolItemView(int id, String name, String picture) {}
