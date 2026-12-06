package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.statistics.ReadingFactor;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

public class GenreReadingFactors {

    private final Map<Genre, ReadingFactor> chosen;

    private final DefaultReadingFactors defaults;

    public GenreReadingFactors(Map<Genre, ReadingFactor> chosen, DefaultReadingFactors defaults) {
        this.chosen = Map.copyOf(chosen);
        this.defaults = defaults;
    }

    public ReadingFactor of(Genre genre) {
        ReadingFactor chosenFactor = chosen.get(genre);
        return chosenFactor == null ? defaults.of(genre) : chosenFactor;
    }

    public BigDecimal averageOf(Set<Genre> genres) {
        if (genres.isEmpty()) {
            return BigDecimal.ONE;
        }
        BigDecimal sum =
                genres.stream().map(this::of).map(ReadingFactor::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        return sum.divide(BigDecimal.valueOf(genres.size()), 4, RoundingMode.HALF_UP);
    }
}
