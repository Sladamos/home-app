package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportLolRunePageView",
        requiredProperties = {"primaryStyle", "primary", "subStyle", "sub", "shards", "games", "winShare"})
public record LolRunePageView(
        LolRuneView primaryStyle,
        List<LolRuneView> primary,
        LolRuneView subStyle,
        List<LolRuneView> sub,
        List<LolRuneView> shards,
        int games,
        double winShare) {

    public LolRunePageView {
        primary = primary == null ? List.of() : List.copyOf(primary);
        sub = sub == null ? List.of() : List.copyOf(sub);
        shards = shards == null ? List.of() : List.copyOf(shards);
    }
}
