package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolCheckedItemView",
        requiredProperties = {"item", "fits"})
public record LolCheckedItemView(LolItemView item, boolean fits) {}
