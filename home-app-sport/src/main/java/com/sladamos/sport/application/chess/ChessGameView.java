package com.sladamos.sport.application.chess;

import com.sladamos.sport.domain.chess.ChessColour;
import com.sladamos.sport.domain.chess.ChessResult;
import com.sladamos.sport.domain.chess.ChessTimeClass;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@Schema(
        name = "SportChessGameView",
        requiredProperties = {
            "playedAt",
            "timeClass",
            "colour",
            "opponent",
            "opponentRating",
            "rating",
            "result",
            "opening",
            "address"
        })
public record ChessGameView(
        Instant playedAt,
        ChessTimeClass timeClass,
        ChessColour colour,
        String opponent,
        int opponentRating,
        int rating,
        ChessResult result,
        String opening,
        String address) {}
