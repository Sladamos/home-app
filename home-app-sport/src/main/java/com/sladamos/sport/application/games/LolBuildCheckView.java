package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "SportLolBuildCheckView",
        requiredProperties = {"items", "missed"})
public record LolBuildCheckView(List<LolCheckedItemView> items, List<LolOptionalItemView> missed) {

    public LolBuildCheckView {
        items = items == null ? List.of() : List.copyOf(items);
        missed = missed == null ? List.of() : List.copyOf(missed);
    }
}
