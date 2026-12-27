package com.sladamos.sport.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "PutSportChessAccountRequest",
        requiredProperties = {"login"})
public record PutChessAccountRequest(String login) {}
