package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolQueue;
import com.sladamos.sport.domain.games.lol.LolServer;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportLolGameView",
        requiredProperties = {
            "id",
            "riotId",
            "server",
            "playedAt",
            "queue",
            "seconds",
            "champion",
            "championPicture",
            "splash",
            "position",
            "win",
            "kills",
            "deaths",
            "assists",
            "minions",
            "points",
            "badge",
            "multikill",
            "mates"
        })
public record LolGameView(
        String id,
        String riotId,
        LolServer server,
        Instant playedAt,
        LolQueue queue,
        int seconds,
        String champion,
        String championPicture,
        String splash,
        String position,
        boolean win,
        int kills,
        int deaths,
        int assists,
        int minions,
        Integer points,
        LolBadge badge,
        LolMultikill multikill,
        List<LolMateView> mates) {

    public LolGameView {
        mates = mates == null ? List.of() : List.copyOf(mates);
    }
}
