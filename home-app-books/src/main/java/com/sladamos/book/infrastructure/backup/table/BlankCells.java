package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.application.backup.BookPart;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.infrastructure.backup.BackedUpBookDocument;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BlankCells {

    private final TableWords tableWords;

    public BlankCells(TableWords tableWords) {
        this.tableWords = tableWords;
    }

    public Set<BookPart> blankIn(TableRow row, BackedUpBookDocument document) {
        Map<BookPart, Boolean> blank = new EnumMap<>(BookPart.class);
        blank.put(BookPart.AUTHORS, isEmpty(row, LibraryColumn.AUTHORS));
        blank.put(BookPart.GENRES, document.genres().isEmpty());
        blank.put(BookPart.SERIES, document.seriesId() == null);
        blank.put(BookPart.PLACE_IN_SERIES, placeInSeriesIsBlank(row, document));
        blank.put(BookPart.VOLUME, document.volumeNumber() == null);
        blank.put(BookPart.PUBLISHER, document.publisher() == null);
        blank.put(BookPart.PUBLICATION_DATE, document.publicationYear() == null);
        blank.put(BookPart.PAGE_COUNT, document.pageCount() == null);
        blank.put(BookPart.BINDING, document.binding() == null);
        blank.put(BookPart.LANGUAGE, document.language() == null);
        blank.put(BookPart.ISBN, document.isbn() == null);
        blank.put(BookPart.COVER_COLOR, document.coverColor() == null);
        blank.put(BookPart.FILM_COVER, isEmpty(row, LibraryColumn.FILM_COVER));
        blank.put(BookPart.RATING, document.rating() == null);
        blank.put(BookPart.FAVORITE, isEmpty(row, LibraryColumn.FAVORITE));
        blank.put(BookPart.COPY, copyIsBlank(row, document));
        blank.put(BookPart.COPY_SINCE, isEmpty(row, LibraryColumn.SINCE));
        blank.put(BookPart.READING, readingIsBlank(row));
        blank.put(BookPart.READ_ON, document.readOn() == null);
        blank.put(BookPart.DESCRIPTION, document.description() == null);
        return blank.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    private boolean isEmpty(TableRow row, LibraryColumn column) {
        return row.text(column).isEmpty();
    }

    private boolean placeInSeriesIsBlank(TableRow row, BackedUpBookDocument document) {
        return document.seriesPart() == null && isEmpty(row, LibraryColumn.SERIES_PLACE);
    }

    private boolean copyIsBlank(TableRow row, BackedUpBookDocument document) {
        Optional<CopyStatus> written = row.text(LibraryColumn.COPY)
                .flatMap(text -> tableWords.copyStatuses().valueOf(text));
        return written.filter(status -> status == document.copyStatus()).isEmpty();
    }

    private boolean readingIsBlank(TableRow row) {
        return row.text(LibraryColumn.READING)
                .flatMap(text -> tableWords.readingStatuses().valueOf(text))
                .isEmpty();
    }
}
