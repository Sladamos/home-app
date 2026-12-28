package com.sladamos.sport.application.chess;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportChessAccountView",
        requiredProperties = {"login"})
public record ChessAccountView(String login) {}
