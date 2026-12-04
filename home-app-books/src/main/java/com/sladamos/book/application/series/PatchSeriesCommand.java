package com.sladamos.book.application.series;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import java.util.List;
import java.util.Set;

public record PatchSeriesCommand(SeriesId id, SeriesName name, Set<Genre> mainGenres, List<List<BookId>> parts) {

    public PatchSeriesCommand {
        parts = parts == null ? null : parts.stream().map(List::copyOf).toList();
    }
}
