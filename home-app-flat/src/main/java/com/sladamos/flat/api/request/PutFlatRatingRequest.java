package com.sladamos.flat.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"stars"})
public record PutFlatRatingRequest(int stars) {}
