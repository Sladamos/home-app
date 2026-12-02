package com.sladamos.book.domain.details;

import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Set;

public record Authors(Authorship authorship, Set<AuthorName> names) {

    public Authors {
        if (authorship == null) {
            throw new InvalidValueException("book.validation.authorship");
        }
        names = names == null ? Set.of() : Set.copyOf(names);
        if (authorship == Authorship.NAMED && names.isEmpty()) {
            throw new BookRuleViolationException("book.authors.required");
        }
        if (authorship != Authorship.NAMED && !names.isEmpty()) {
            throw new BookRuleViolationException("book.authors.unnamedWithNames");
        }
    }

    public Authors(Set<AuthorName> names) {
        this(Authorship.NAMED, names);
    }

    public Authors(Authorship authorship) {
        this(authorship, Set.of());
    }
}
