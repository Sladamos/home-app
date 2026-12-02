package com.sladamos.book.application.series;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.series.SeriesId;
import java.util.List;

public record ReorderSeriesCommand(SeriesId series, List<List<BookId>> parts) {

    public ReorderSeriesCommand {
        parts = parts == null ? List.of() : parts.stream().map(List::copyOf).toList();
    }
}
