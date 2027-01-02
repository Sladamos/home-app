package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolRuneView",
        requiredProperties = {"id", "name", "picture"})
public record LolRuneView(int id, String name, String picture) {}
