package com.sladamos.book.application.lookup;

import java.util.List;

public record IsbnCandidate(
        String isbn,
        String title,
        List<String> authors,
        String publisher,
        Integer year,
        boolean samePublisher,
        boolean sameYear) {

    public IsbnCandidate {
        authors = List.copyOf(authors);
    }
}
