package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.statistics.ReadingPace;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class PagesReadingTimeEstimate implements ReadingTimeEstimate {

    private final ReadingPace pace;

    private final GenreReadingFactors genreReadingFactors;

    public PagesReadingTimeEstimate(ReadingPace pace, GenreReadingFactors genreReadingFactors) {
        this.pace = pace;
        this.genreReadingFactors = genreReadingFactors;
    }

    @Override
    public long minutes(Book book) {
        PageCount pageCount = book.edition().pageCount();
        if (pageCount == null) {
            return 0;
        }
        BigDecimal factor = genreReadingFactors.averageOf(book.genres());
        BigDecimal pages = BigDecimal.valueOf(pageCount.value());
        return pages.multiply(pace.minutesPerPage())
                .multiply(factor)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact();
    }
}
