package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "PutSportCsAccountRequest",
        requiredProperties = {"profile"})
public record PutCsAccountRequest(String profile) {}
