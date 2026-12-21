package com.sladamos.flat.application.flat;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"mine", "partner"})
public record FlatRatingsView(int mine, int partner) {}
