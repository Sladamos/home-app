package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsMultikillsView",
        requiredProperties = {"three", "four", "five"})
public record CsMultikillsView(
        int three,
        int four,
        int five) {}
