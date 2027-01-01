package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsSkillsView",
        requiredProperties = {"aim", "positioning", "utility", "clutch", "opening"})
public record CsSkillsView(
        double aim,
        double positioning,
        double utility,
        double clutch,
        double opening) {}
