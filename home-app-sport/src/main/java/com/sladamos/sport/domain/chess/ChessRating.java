package com.sladamos.sport.domain.chess;

import java.util.Optional;

public record ChessRating(ChessTimeClass timeClass, int current, Optional<Integer> best) {

    public ChessRating {
        best = best == null ? Optional.empty() : best;
    }
}
