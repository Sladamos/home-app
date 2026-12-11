package com.sladamos.book.application.backup;

import com.sladamos.book.domain.series.Series;
import java.util.List;

public record LibraryRestorePlan(List<Series> series, List<PlannedBook> books) {

    public LibraryRestorePlan {
        series = List.copyOf(series);
        books = List.copyOf(books);
    }
}
