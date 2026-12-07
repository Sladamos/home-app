package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;
import java.util.List;

public record BookShelvesView(
        List<ShelfCount> shelves,
        List<ReadingCount> readingCounts,
        List<BookSummary> currentlyReading,
        int trashedBooks,
        List<BookReference> booksWithoutIsbn) {}
