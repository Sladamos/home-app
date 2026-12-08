package com.sladamos.book.application.shelf;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.query.AuthorsView;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MissingDataCheckTest {

    private final MissingDataCheck missingDataCheck = new MissingDataCheck();

    @Test
    void findsNothingMissingInACompleteBook() {
        EditionView edition =
                new EditionView("9788375780635", "Znak", 2019, null, Binding.HARDCOVER, "pl", 320, false, null, null);
        DetailsView details = new DetailsView(List.of("Fantastyka"), null, 4, false, "#b3262d", edition, null);

        assertThat(missingDataCheck.missingIn(book(details, UUID.randomUUID()))).isEmpty();
    }

    @Test
    void findsEveryMissingPartOfAnEmptyBook() {
        EditionView edition = new EditionView(" ", "", null, null, null, null, null, false, null, null);
        DetailsView details = new DetailsView(List.of(), " ", null, false, "#b3262d", edition, null);

        assertThat(missingDataCheck.missingIn(finished(book(details, null))))
                .containsExactly(
                        MissingData.ISBN,
                        MissingData.PUBLISHER,
                        MissingData.PUBLICATION_YEAR,
                        MissingData.PAGE_COUNT,
                        MissingData.BINDING,
                        MissingData.LANGUAGE,
                        MissingData.GENRES,
                        MissingData.RATING,
                        MissingData.COVER);
    }

    @Test
    void doesNotAskForADescription() {
        EditionView edition =
                new EditionView("9788375780635", "Znak", 2019, null, Binding.HARDCOVER, "pl", 320, false, null, null);
        DetailsView details = new DetailsView(List.of("Fantastyka"), null, 4, false, "#b3262d", edition, null);

        assertThat(missingDataCheck.missingIn(book(details, UUID.randomUUID()))).isEmpty();
    }

    @Test
    void countsAPublicationDateAsTheYear() {
        EditionView edition = new EditionView(
                "9788375780635",
                "Znak",
                null,
                LocalDate.of(2019, 5, 1),
                Binding.HARDCOVER,
                "pl",
                320,
                false,
                null,
                null);
        DetailsView details = new DetailsView(List.of("Fantastyka"), null, 4, false, "#b3262d", edition, null);

        assertThat(missingDataCheck.missingIn(book(details, UUID.randomUUID()))).isEmpty();
    }

    @Test
    void findsMissingDataOfABookWithoutAnEdition() {
        DetailsView details = new DetailsView(List.of("Fantastyka"), null, 4, false, "#b3262d", null, null);

        assertThat(missingDataCheck.missingIn(book(details, UUID.randomUUID())))
                .containsExactly(
                        MissingData.ISBN,
                        MissingData.PUBLISHER,
                        MissingData.PUBLICATION_YEAR,
                        MissingData.PAGE_COUNT,
                        MissingData.BINDING,
                        MissingData.LANGUAGE);
    }

    @Test
    void doesNotAskForTheRatingOfABookNotReadYet() {
        EditionView edition =
                new EditionView("9788375780635", "Znak", 2019, null, Binding.HARDCOVER, "pl", 320, false, null, null);
        DetailsView details = new DetailsView(List.of("Fantastyka"), null, null, false, "#b3262d", edition, null);

        assertThat(missingDataCheck.missingIn(book(details, UUID.randomUUID()))).isEmpty();
    }

    @Test
    void asksForTheRatingOfAReadBook() {
        EditionView edition =
                new EditionView("9788375780635", "Znak", 2019, null, Binding.HARDCOVER, "pl", 320, false, null, null);
        DetailsView details = new DetailsView(List.of("Fantastyka"), null, null, false, "#b3262d", edition, null);

        assertThat(missingDataCheck.missingIn(finished(book(details, UUID.randomUUID()))))
                .containsExactly(MissingData.RATING);
    }

    private BookSummary finished(BookSummary book) {
        ReadingView reading = new ReadingView(ReadingStatus.FINISHED, null);
        return new BookSummary(
                book.id(),
                book.title(),
                book.authors(),
                book.details(),
                book.copy(),
                reading,
                book.coverId(),
                book.times());
    }

    private BookSummary book(DetailsView details, UUID coverId) {
        AuthorsView authors = new AuthorsView(Authorship.NAMED, List.of("Ktoś"));
        CopyView copy = new CopyView(CopyStatus.ON_SHELF, null, null);
        ReadingView reading = new ReadingView(ReadingStatus.NOT_READ, null);
        RecordTimes times = new RecordTimes(Instant.EPOCH, Instant.EPOCH);
        return new BookSummary(UUID.randomUUID(), "Tytuł", authors, details, copy, reading, coverId, times);
    }
}
