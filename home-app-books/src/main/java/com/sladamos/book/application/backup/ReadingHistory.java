package com.sladamos.book.application.backup;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.statistics.BookAward;
import com.sladamos.book.domain.statistics.ReadingChallenge;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record ReadingHistory(
        List<ReadingChallenge> challenges,
        List<BookAward> awards,
        ReadingPace pace,
        Map<Genre, ReadingFactor> factors) {

    public ReadingHistory {
        challenges = List.copyOf(challenges);
        awards = List.copyOf(awards);
        factors = Map.copyOf(factors);
    }

    public ReadingHistory() {
        this(List.of(), List.of(), null, Map.of());
    }

    public Optional<ReadingPace> chosenPace() {
        return Optional.ofNullable(pace);
    }
}
