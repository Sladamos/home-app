package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MissingDataCheck {

    private static final EditionView NO_EDITION =
            new EditionView(null, null, null, null, null, null, null, false, null, null);

    public List<MissingData> missingIn(BookSummary book) {
        DetailsView details = book.details();
        EditionView edition = Optional.ofNullable(details.edition()).orElse(NO_EDITION);
        List<MissingData> missing = new ArrayList<>();
        addWhen(missing, isBlank(edition.isbn()), MissingData.ISBN);
        addWhen(missing, isBlank(edition.publisher()), MissingData.PUBLISHER);
        addWhen(
                missing,
                edition.publicationYear() == null && edition.publicationDate() == null,
                MissingData.PUBLICATION_YEAR);
        addWhen(missing, edition.pageCount() == null, MissingData.PAGE_COUNT);
        addWhen(missing, edition.binding() == null, MissingData.BINDING);
        addWhen(missing, isBlank(edition.language()), MissingData.LANGUAGE);
        addWhen(missing, details.genres() == null || details.genres().isEmpty(), MissingData.GENRES);
        addWhen(missing, isRead(book) && details.rating() == null, MissingData.RATING);
        addWhen(missing, book.coverId() == null, MissingData.COVER);
        return missing;
    }

    private void addWhen(List<MissingData> missing, boolean lacking, MissingData missingData) {
        if (lacking) {
            missing.add(missingData);
        }
    }

    private boolean isRead(BookSummary book) {
        return book.reading().status() == ReadingStatus.FINISHED;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
