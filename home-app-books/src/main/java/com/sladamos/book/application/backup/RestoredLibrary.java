package com.sladamos.book.application.backup;

import java.util.List;

public record RestoredLibrary(List<RestoredBook> books) {

    public RestoredLibrary {
        books = List.copyOf(books);
    }
}
