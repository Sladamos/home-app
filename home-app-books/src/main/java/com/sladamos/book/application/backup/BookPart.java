package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.series.SeriesPlacement;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public enum BookPart {
    TITLE(BookSnapshot::title),
    AUTHORS(BookSnapshot::authors),
    GENRES(book -> book.details().genres()),
    SERIES(book -> Optional.ofNullable(book.details().series()).map(SeriesPlacement::series)),
    PLACE_IN_SERIES(book -> Optional.ofNullable(book.details().series()).map(SeriesPlacement::position)),
    VOLUME(book -> book.details().edition().volume()),
    PUBLISHER(book -> book.details().edition().publisher()),
    PUBLICATION_DATE(book -> book.details().edition().publication()),
    PAGE_COUNT(book -> book.details().edition().pageCount()),
    BINDING(book -> book.details().edition().binding()),
    LANGUAGE(book -> book.details().edition().language()),
    ISBN(book -> book.details().edition().isbn()),
    COVER_COLOR(book -> book.details().coverColor()),
    FILM_COVER(book -> book.details().edition().filmCover()),
    RATING(book -> book.details().rating()),
    FAVORITE(book -> book.details().favorite()),
    COPY(book -> List.of(book.copy().status(), book.copy().person())),
    COPY_SINCE(book -> book.copy().since()),
    READING(book -> book.reading().status()),
    READ_ON(book -> book.reading().finishedOn()),
    DESCRIPTION(book -> book.details().description()),
    TRASH(BookSnapshot::trashedAt);

    private final Function<BookSnapshot, Object> value;

    BookPart(Function<BookSnapshot, Object> value) {
        this.value = value;
    }

    public Object of(BookSnapshot book) {
        return value.apply(book);
    }
}
