package com.sladamos.book.domain.details;

import com.sladamos.book.domain.series.SeriesPlacement;
import java.util.Set;

public record BookDetails(
        Set<Genre> genres,
        Description description,
        Rating rating,
        boolean favorite,
        CoverColor coverColor,
        Edition edition,
        SeriesPlacement series) {

    public BookDetails withSeries(SeriesPlacement newSeries) {
        return new BookDetails(genres, description, rating, favorite, coverColor, edition, newSeries);
    }
}
