package com.sladamos.book.domain;

import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadingState;
import java.time.Instant;
import java.util.Set;

public record BookSnapshot(
        BookId id,
        Title title,
        Set<AuthorName> authors,
        Set<Genre> genres,
        Isbn isbn,
        Description description,
        Publisher publisher,
        PageCount pageCount,
        Rating rating,
        boolean favorite,
        CoverId cover,
        CopyState copy,
        ReadingState reading,
        Instant trashedAt) {

    public BookSnapshot duplicatedAs(BookId newId, Title newTitle) {
        return new BookSnapshot(
                newId,
                newTitle,
                authors,
                genres,
                isbn,
                description,
                publisher,
                pageCount,
                rating,
                favorite,
                null,
                copy,
                reading,
                null);
    }

    public BookSnapshot withCover(CoverId newCover) {
        return new BookSnapshot(
                id,
                title,
                authors,
                genres,
                isbn,
                description,
                publisher,
                pageCount,
                rating,
                favorite,
                newCover,
                copy,
                reading,
                trashedAt);
    }
}
