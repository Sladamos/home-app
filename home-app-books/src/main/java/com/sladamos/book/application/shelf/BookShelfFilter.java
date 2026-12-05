package com.sladamos.book.application.shelf;

import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.series.SeriesId;

public record BookShelfFilter(
        BookShelf shelf,
        ReadingShelf reading,
        String text,
        PaletteColor color,
        Binding binding,
        Language language,
        SeriesId series) {

    public BookShelfFilter {
        if (shelf == null) {
            throw new InvalidValueException("book.validation.shelf");
        }
        text = text == null ? "" : text.strip();
    }

    public BookShelfFilter(BookShelf shelf) {
        this(shelf, null, "", null, null, null, null);
    }
}
