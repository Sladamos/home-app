package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;
import java.util.List;
import java.util.UUID;

public record SeriesStack(
        UUID id, String name, int books, int finishedBooks, List<BookSummary> firstBooks, List<String> authors) {}
