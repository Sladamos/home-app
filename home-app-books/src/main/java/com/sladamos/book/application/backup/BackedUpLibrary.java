package com.sladamos.book.application.backup;

import com.sladamos.book.domain.series.Series;
import java.util.List;

public record BackedUpLibrary(List<Series> series, List<BackedUpBook> books, boolean withCovers) {

    public BackedUpLibrary {
        series = series == null ? List.of() : List.copyOf(series);
        books = books == null ? List.of() : List.copyOf(books);
    }
}
