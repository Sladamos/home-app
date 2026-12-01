package com.sladamos.book.domain;

import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadingState;
import java.util.Set;

public record InitialBookState(Title title, Set<AuthorName> authors, CopyState copy, ReadingState reading) {

    public InitialBookState {
        if (copy == null) {
            throw new InvalidValueException("book.validation.copy");
        }
        if (reading == null) {
            throw new InvalidValueException("book.validation.reading");
        }
    }

    public InitialBookState(Title title, Set<AuthorName> authors) {
        this(title, authors, new CopyOnShelf(), new NotRead());
    }
}
