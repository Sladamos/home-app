package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportLolMatchPlayerView",
        requiredProperties = {
            "riotId",
            "icon",
            "team",
            "win",
            "own",
            "champion",
            "championPicture",
            "items",
            "spells",
            "keystone",
            "kills",
            "deaths",
            "assists",
            "damage",
            "vision",
            "minions",
            "rank"
        })
public record LolMatchPlayerView(
        String riotId,
        String icon,
        int team,
        boolean win,
        boolean own,
        String champion,
        String championPicture,
        List<String> items,
        List<String> spells,
        String keystone,
        int kills,
        int deaths,
        int assists,
        int damage,
        int vision,
        int minions,
        LolRankView rank) {

    public LolMatchPlayerView {
        items = items == null ? List.of() : List.copyOf(items);
        spells = spells == null ? List.of() : List.copyOf(spells);
    }
}
