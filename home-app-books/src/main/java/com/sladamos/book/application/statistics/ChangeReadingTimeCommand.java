package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.statistics.ReadingFactor;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.util.Map;

public record ChangeReadingTimeCommand(ReadingPace pace, Map<GenreId, ReadingFactor> factors) {

    public ChangeReadingTimeCommand {
        factors = Map.copyOf(factors);
    }
}
