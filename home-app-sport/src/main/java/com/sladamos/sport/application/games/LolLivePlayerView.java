package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolLivePlayerView",
        requiredProperties = {"riotId", "icon", "team", "own", "champion", "championPicture", "rank", "winShare"})
public record LolLivePlayerView(
        String riotId,
        String icon,
        int team,
        boolean own,
        String champion,
        String championPicture,
        LolRankView rank,
        Integer winShare) {}
