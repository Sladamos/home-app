package com.sladamos.sport.application.chess;

import com.sladamos.sport.domain.chess.ChessTimeClass;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "SportChessRatingView",
        requiredProperties = {"timeClass", "current", "best"})
public record ChessRatingView(ChessTimeClass timeClass, int current, Integer best) {}
