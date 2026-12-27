package com.sladamos.sport.application.chess;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;

@Schema(
        name = "SportChessView",
        requiredProperties = {"login", "readAt", "ratings", "tacticsHighest", "games"})
public record ChessView(
        String login,
        Instant readAt,
        List<ChessRatingView> ratings,
        Integer tacticsHighest,
        List<ChessGameView> games) {}
