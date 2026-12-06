package com.sladamos.book.infrastructure.backup;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record ReadingHistoryDocument(
        List<ChallengeDocument> challenges, List<AwardDocument> awards, String pace, List<GenreFactorDocument> genres) {

    public ReadingHistoryDocument {
        challenges = challenges == null ? List.of() : challenges;
        awards = awards == null ? List.of() : awards;
        genres = genres == null ? List.of() : genres;
    }

    public record ChallengeDocument(int year, int books, Integer pages) {}

    public record AwardDocument(
            String period, UUID bookId, String title, String authors, String coverColor, String choice) {}

    public record GenreFactorDocument(String genre, BigDecimal factor) {}
}
