package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(
        name = "SportCsMateView",
        requiredProperties = {"steamId", "name", "avatar", "matches", "wins", "kills", "deaths", "lastAt"})
public record CsMateView(
        String steamId,
        String name,
        String avatar,
        int matches,
        int wins,
        int kills,
        int deaths,
        Instant lastAt) {}
