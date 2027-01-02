package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportLolBuildView",
        requiredProperties = {"items", "boots", "games", "winShare"})
public record LolBuildView(List<LolItemView> items, LolItemView boots, int games, double winShare) {

    public LolBuildView {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
