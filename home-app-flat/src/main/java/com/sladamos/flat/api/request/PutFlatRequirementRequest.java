package com.sladamos.flat.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"weight", "required"})
public record PutFlatRequirementRequest(int weight, boolean required, Integer limit) {}
