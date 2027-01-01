package com.sladamos.book.infrastructure.persistence;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Authors and genres of the books on the shelf, sorted by name and keyed by the book. */
public record ShelfNames(Map<UUID, List<String>> authors, Map<UUID, List<String>> genres) {

    public List<String> authorsOf(UUID bookId) {
        return authors.getOrDefault(bookId, List.of());
    }

    public List<String> genresOf(UUID bookId) {
        return genres.getOrDefault(bookId, List.of());
    }
}
