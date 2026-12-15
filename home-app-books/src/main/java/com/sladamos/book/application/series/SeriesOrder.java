package com.sladamos.book.application.series;

import com.sladamos.book.domain.BookId;
import java.util.List;

public record SeriesOrder(List<List<BookId>> parts, List<BookId> unnumbered) {

    public SeriesOrder {
        parts = parts == null ? null : parts.stream().map(List::copyOf).toList();
        unnumbered = unnumbered == null ? null : List.copyOf(unnumbered);
    }
}
