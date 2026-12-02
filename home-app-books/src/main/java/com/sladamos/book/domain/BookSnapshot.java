package com.sladamos.book.domain;

import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadingState;
import java.time.Instant;

public record BookSnapshot(
        BookId id,
        Title title,
        Authors authors,
        BookDetails details,
        CoverId cover,
        CopyState copy,
        ReadingState reading,
        Instant trashedAt) {

    public BookSnapshot duplicatedAs(BookId newId, Title newTitle) {
        return new BookSnapshot(newId, newTitle, authors, details, null, copy, reading, null);
    }

    public BookSnapshot withDetails(BookDetails newDetails) {
        return new BookSnapshot(id, title, authors, newDetails, cover, copy, reading, trashedAt);
    }

    public BookSnapshot withCover(CoverId newCover) {
        return new BookSnapshot(id, title, authors, details, newCover, copy, reading, trashedAt);
    }
}
