package com.sladamos.sport.application.games;

import com.sladamos.sport.domain.games.lol.LolServer;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportLolAccountStateView",
        requiredProperties = {"riotId", "server", "icon", "level", "ranks", "live", "problem"})
public record LolAccountStateView(
        String riotId,
        LolServer server,
        String icon,
        Integer level,
        List<LolRankView> ranks,
        LolLiveView live,
        String problem) {

    public LolAccountStateView {
        ranks = ranks == null ? List.of() : List.copyOf(ranks);
    }
}
