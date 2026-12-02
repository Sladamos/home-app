package com.sladamos.book.application.shelf;

import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.exception.InvalidValueException;

public record BookShelfFilter(BookShelf shelf, String text, CoverColor color, Binding binding, Language language) {

    public BookShelfFilter {
        if (shelf == null) {
            throw new InvalidValueException("book.validation.shelf");
        }
        text = text == null ? "" : text.strip();
    }

    public BookShelfFilter(BookShelf shelf) {
        this(shelf, "", null, null, null);
    }
}
