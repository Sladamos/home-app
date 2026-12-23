package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class MissingDataCheck {

    private static final EditionView NO_EDITION =
            new EditionView(null, null, null, null, null, null, null, false, null, null);

    public List<MissingData> missingIn(BookSummary book) {
        DetailsView details = book.details();
        EditionView edition = Optional.ofNullable(details.edition()).orElse(NO_EDITION);
        Map<MissingData, Boolean> lacking = new LinkedHashMap<>();
        lacking.put(MissingData.ISBN, isBlank(edition.isbn()));
        lacking.put(MissingData.PUBLISHER, isBlank(edition.publisher()));
        lacking.put(
                MissingData.PUBLICATION_YEAR, edition.publicationYear() == null && edition.publicationDate() == null);
        lacking.put(MissingData.PAGE_COUNT, edition.pageCount() == null);
        lacking.put(MissingData.BINDING, edition.binding() == null);
        lacking.put(MissingData.LANGUAGE, isBlank(edition.language()));
        lacking.put(
                MissingData.GENRES, details.genres() == null || details.genres().isEmpty());
        lacking.put(MissingData.RATING, isRead(book) && details.rating() == null);
        lacking.put(MissingData.COVER, book.coverId() == null);
        return lacking.entrySet().stream()
                .filter(Map.Entry::getValue)
                .map(Map.Entry::getKey)
                .toList();
    }

    private boolean isRead(BookSummary book) {
        return book.reading().status() == ReadingStatus.FINISHED;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
