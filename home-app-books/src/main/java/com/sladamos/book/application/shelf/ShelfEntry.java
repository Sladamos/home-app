package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;

public record ShelfEntry(BookSummary book, SeriesStack series) {}
