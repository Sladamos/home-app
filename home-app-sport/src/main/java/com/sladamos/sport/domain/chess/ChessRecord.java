package com.sladamos.sport.domain.chess;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record ChessRecord(List<ChessRating> ratings, Optional<Integer> tacticsHighest, List<ChessGame> games) {

    public ChessRecord {
        ratings = ratings == null ? List.of() : List.copyOf(ratings);
        tacticsHighest = tacticsHighest == null ? Optional.empty() : tacticsHighest;
        games = games == null
                ? List.of()
                : games.stream()
                        .sorted(Comparator.comparing(ChessGame::playedAt))
                        .toList();
    }
}
