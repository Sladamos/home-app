package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "PutSportGameKeyRequest",
        requiredProperties = {"value"})
public record PutGameKeyRequest(String value) {}
