package com.sladamos.sport.domain.chess;

import java.time.Instant;

public record ChessGame(
        Instant playedAt,
        ChessTimeClass timeClass,
        ChessColour colour,
        String opponent,
        int opponentRating,
        int rating,
        ChessResult result,
        ChessOpening opening,
        String address) {}
