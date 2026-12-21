package com.sladamos.flat.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"bright", "quiet", "kitchen"})
public record FlatImpressionsRequest(int bright, int quiet, int kitchen) {}
