package com.sladamos.sport.application.games;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportLolOptionalItemView",
        requiredProperties = {"item", "share", "fits", "against", "againstShare"})
public record LolOptionalItemView(
        LolItemView item, double share, boolean fits, LolPickView against, double againstShare) {}
