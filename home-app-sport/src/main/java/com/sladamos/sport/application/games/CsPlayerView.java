package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportCsPlayerView",
        requiredProperties = {
            "steamId",
            "name",
            "avatar",
            "own",
            "ally",
            "mate",
            "kills",
            "deaths",
            "assists",
            "damagePerRound",
            "headshotShare"
        })
public record CsPlayerView(
        String steamId,
        String name,
        String avatar,
        boolean own,
        boolean ally,
        boolean mate,
        int kills,
        int deaths,
        int assists,
        int damagePerRound,
        int headshotShare) {}
