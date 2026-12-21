package com.sladamos.flat.application.flat;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"bright", "quiet", "kitchen"})
public record FlatImpressionsView(int bright, int quiet, int kitchen) {}
