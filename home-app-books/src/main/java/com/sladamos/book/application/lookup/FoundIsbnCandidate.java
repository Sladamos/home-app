package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Isbn;
import java.util.List;

public record FoundIsbnCandidate(Isbn isbn, String title, List<String> authors, String publisher, Integer year) {

    public FoundIsbnCandidate {
        authors = List.copyOf(authors);
    }
}
