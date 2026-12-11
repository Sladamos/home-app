package com.sladamos.book.application.query;

import java.util.Optional;
import java.util.UUID;

public record CoverLook(String author, String color, UUID coverId, Integer volumeNumber) {

    public CoverLook(BookSummary book) {
        this(
                book.authors().names().stream().findFirst().orElse(null),
                book.details().coverColor(),
                book.coverId(),
                Optional.ofNullable(book.details().edition())
                        .map(EditionView::volumeNumber)
                        .orElse(null));
    }
}
