package com.sladamos.book.application.backup;

import java.util.List;

public record RestoredLibrary(int books, List<BookWithoutIsbn> booksWithoutIsbn) {

    public RestoredLibrary {
        booksWithoutIsbn = List.copyOf(booksWithoutIsbn);
    }
}
