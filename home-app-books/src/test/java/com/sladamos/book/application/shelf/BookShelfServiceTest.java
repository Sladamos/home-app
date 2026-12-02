package com.sladamos.book.application.shelf;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.query.AuthorsView;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookShelfServiceTest {

    private final BookSummary zemsta = book("Zemsta", "Aleksander Fredro", CopyStatus.ON_SHELF, ReadingStatus.FINISHED)
            .rated(3)
            .colored(CoverColor.RED)
            .bound(Binding.HARDCOVER)
            .writtenIn("pl")
            .addedOnDay(1)
            .build();
    private final BookSummary lalka = book("Lalka", "Bolesław Prus", CopyStatus.LENT_TO, ReadingStatus.NOT_READ)
            .rated(5)
            .favorite()
            .colored(CoverColor.DARK_BLUE, CoverColor.WHITE)
            .bound(Binding.PAPERBACK)
            .writtenIn("pl")
            .addedOnDay(2)
            .build();
    private final BookSummary lodz = book("Łódź", "Ewa Ąbacka", CopyStatus.WISHLIST, ReadingStatus.NOT_READ)
            .colored(CoverColor.BLACK)
            .writtenIn("en")
            .addedOnDay(3)
            .build();
    private final BookSummary diuna = book("Diuna", "Frank Herbert", CopyStatus.BORROWED_FROM, ReadingStatus.READING)
            .rated(4)
            .favorite()
            .colored(CoverColor.GOLD, CoverColor.BLUE)
            .bound(Binding.PAPERBACK)
            .addedOnDay(4)
            .build();
    private final BookSummary emancypantki = book(
                    "Emancypantki", "Bolesław Prus", CopyStatus.RETURNED_TO_OWNER, ReadingStatus.READING)
            .addedOnDay(5)
            .build();

    private final TrashedBook trashed =
            new TrashedBook(UUID.randomUUID(), "Stara", new AuthorsView(Authorship.NAMED, List.of("Ktoś")), null);

    private final BookShelfService bookShelfService = new BookShelfService(
            new ShelfBookQueries(List.of(zemsta, lalka, lodz, diuna, emancypantki), List.of(trashed)));

    private SummaryBuilder book(String title, String author, CopyStatus copy, ReadingStatus reading) {
        return new SummaryBuilder(title, author, copy, reading);
    }

    private List<String> titlesOf(BookShelfPage page) {
        return page.books().stream().map(BookSummary::title).toList();
    }

    private List<String> titlesOn(BookShelf shelf, String text, BookShelfSort sort) {
        BookShelfFilter filter = new BookShelfFilter(shelf, text, null, null, null);
        return titlesMatching(filter, sort);
    }

    private List<String> titlesMatching(BookShelfFilter filter, BookShelfSort sort) {
        BookShelfPageQuery query = new BookShelfPageQuery(filter, sort, 0, 12);
        BookShelfPage page = bookShelfService.page(query);
        return titlesOf(page);
    }

    private BookShelfPage pageOfTwo(int page) {
        BookShelfPageQuery query =
                new BookShelfPageQuery(new BookShelfFilter(BookShelf.ALL), BookShelfSort.TITLE, page, 2);
        return bookShelfService.page(query);
    }

    @Test
    void shouldSortTitlesInPolishAlphabeticalOrder() {
        assertThat(titlesOn(BookShelf.ALL, "", BookShelfSort.TITLE))
                .containsExactly("Diuna", "Emancypantki", "Lalka", "Łódź", "Zemsta");
    }

    @Test
    void shouldSortByFirstAuthorThenTitle() {
        assertThat(titlesOn(BookShelf.ALL, "", BookShelfSort.AUTHOR))
                .containsExactly("Zemsta", "Emancypantki", "Lalka", "Łódź", "Diuna");
    }

    @Test
    void shouldSortByRatingWithUnratedLast() {
        assertThat(titlesOn(BookShelf.ALL, "", BookShelfSort.RATING))
                .containsExactly("Lalka", "Diuna", "Zemsta", "Emancypantki", "Łódź");
    }

    @Test
    void shouldSortRecentlyAddedFirst() {
        assertThat(titlesOn(BookShelf.ALL, "", BookShelfSort.RECENTLY_ADDED))
                .containsExactly("Emancypantki", "Diuna", "Łódź", "Lalka", "Zemsta");
    }

    @Test
    void shouldFindByPartOfTitleOrAuthorIgnoringCase() {
        assertThat(titlesOn(BookShelf.ALL, "PRUS", BookShelfSort.TITLE)).containsExactly("Emancypantki", "Lalka");
        assertThat(titlesOn(BookShelf.ALL, " łód ", BookShelfSort.TITLE)).containsExactly("Łódź");
        assertThat(titlesOn(BookShelf.ALL, "nic", BookShelfSort.TITLE)).isEmpty();
    }

    @Test
    void shouldShowOnlyBooksOfChosenShelf() {
        assertThat(titlesOn(BookShelf.ON_SHELF, "", BookShelfSort.TITLE)).containsExactly("Zemsta");
        assertThat(titlesOn(BookShelf.LENT_TO, "", BookShelfSort.TITLE)).containsExactly("Lalka");
        assertThat(titlesOn(BookShelf.BORROWED_FROM, "", BookShelfSort.TITLE)).containsExactly("Diuna");
        assertThat(titlesOn(BookShelf.RETURNED_TO_OWNER, "", BookShelfSort.TITLE))
                .containsExactly("Emancypantki");
        assertThat(titlesOn(BookShelf.WISHLIST, "", BookShelfSort.TITLE)).containsExactly("Łódź");
        assertThat(titlesOn(BookShelf.READING, "", BookShelfSort.TITLE)).containsExactly("Diuna", "Emancypantki");
        assertThat(titlesOn(BookShelf.FINISHED, "", BookShelfSort.TITLE)).containsExactly("Zemsta");
        assertThat(titlesOn(BookShelf.FAVORITE, "", BookShelfSort.TITLE)).containsExactly("Diuna", "Lalka");
        assertThat(titlesOn(BookShelf.READING, "prus", BookShelfSort.TITLE)).containsExactly("Emancypantki");
    }

    @Test
    void shouldCutPagesAndCountAllMatchingBooks() {
        BookShelfPage second = pageOfTwo(1);
        BookShelfPage last = pageOfTwo(2);
        BookShelfPage beyond = pageOfTwo(7);

        assertThat(titlesOf(second)).containsExactly("Lalka", "Łódź");
        assertThat(second.page()).isEqualTo(1);
        assertThat(second.size()).isEqualTo(2);
        assertThat(second.totalBooks()).isEqualTo(5);
        assertThat(second.totalPages()).isEqualTo(3);
        assertThat(titlesOf(last)).containsExactly("Zemsta");
        assertThat(beyond.books()).isEmpty();
        assertThat(beyond.totalBooks()).isEqualTo(5);
    }

    @Test
    void shouldCountBooksOnEveryShelfAndListWhatIsBeingRead() {
        BookShelvesView shelves = bookShelfService.shelves();

        assertThat(shelves.shelves())
                .containsExactly(
                        new ShelfCount(BookShelf.ALL, 5),
                        new ShelfCount(BookShelf.ON_SHELF, 1),
                        new ShelfCount(BookShelf.LENT_TO, 1),
                        new ShelfCount(BookShelf.BORROWED_FROM, 1),
                        new ShelfCount(BookShelf.RETURNED_TO_OWNER, 1),
                        new ShelfCount(BookShelf.WISHLIST, 1),
                        new ShelfCount(BookShelf.READING, 2),
                        new ShelfCount(BookShelf.FINISHED, 1),
                        new ShelfCount(BookShelf.FAVORITE, 2));
        assertThat(shelves.currentlyReading()).containsExactly(diuna, emancypantki);
        assertThat(shelves.trashedBooks()).isEqualTo(1);
    }

    @Test
    void shouldFindColorTogetherWithItsShades() {
        BookShelfFilter blue = new BookShelfFilter(BookShelf.ALL, "", CoverColor.BLUE, null, null);
        BookShelfFilter darkBlue = new BookShelfFilter(BookShelf.ALL, "", CoverColor.DARK_BLUE, null, null);

        assertThat(titlesMatching(blue, BookShelfSort.TITLE)).containsExactly("Diuna", "Lalka");
        assertThat(titlesMatching(darkBlue, BookShelfSort.TITLE)).containsExactly("Lalka");
    }

    @Test
    void shouldFilterByBindingAndLanguage() {
        BookShelfFilter hardcover = new BookShelfFilter(BookShelf.ALL, "", null, Binding.HARDCOVER, null);
        BookShelfFilter polish = new BookShelfFilter(BookShelf.ALL, "", null, null, new Language("pl"));
        BookShelfFilter polishPaperback =
                new BookShelfFilter(BookShelf.ALL, "", null, Binding.PAPERBACK, new Language("pl"));

        assertThat(titlesMatching(hardcover, BookShelfSort.TITLE)).containsExactly("Zemsta");
        assertThat(titlesMatching(polish, BookShelfSort.TITLE)).containsExactly("Lalka", "Zemsta");
        assertThat(titlesMatching(polishPaperback, BookShelfSort.TITLE)).containsExactly("Lalka");
    }

    @Test
    void shouldSortByMainColorInPaletteOrder() {
        assertThat(titlesOn(BookShelf.ALL, "", BookShelfSort.COLORS))
                .containsExactly("Łódź", "Diuna", "Zemsta", "Emancypantki", "Lalka");
    }

    @Test
    void shouldPutBooksWithoutNamedAuthorLastWhenSortingByAuthor() {
        BookSummary anthology = book("Antologia", "", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .build();
        BookShelfService anthologyShelfService =
                new BookShelfService(new ShelfBookQueries(List.of(anthology, zemsta), List.of()));
        BookShelfPageQuery query =
                new BookShelfPageQuery(new BookShelfFilter(BookShelf.ALL), BookShelfSort.AUTHOR, 0, 12);

        BookShelfPage page = anthologyShelfService.page(query);

        assertThat(titlesOf(page)).containsExactly("Zemsta", "Antologia");
    }

    @Test
    void shouldAnswerEmptyShelfWithNoPages() {
        BookShelfService emptyShelfService = new BookShelfService(new ShelfBookQueries(List.of(), List.of()));
        BookShelfPageQuery query =
                new BookShelfPageQuery(new BookShelfFilter(BookShelf.ALL), BookShelfSort.TITLE, 0, 12);

        BookShelfPage page = emptyShelfService.page(query);
        BookShelvesView shelves = emptyShelfService.shelves();

        assertThat(page.books()).isEmpty();
        assertThat(page.totalPages()).isZero();
        assertThat(shelves.currentlyReading()).isEmpty();
    }

    private static final class SummaryBuilder {

        private final String title;
        private final String author;
        private final CopyStatus copy;
        private final ReadingStatus reading;
        private Integer rating;
        private boolean favorite;
        private List<CoverColor> colors = List.of(CoverColor.PURPLE);
        private Binding binding;
        private String language;
        private Instant added = Instant.EPOCH;

        private SummaryBuilder(String title, String author, CopyStatus copy, ReadingStatus reading) {
            this.title = title;
            this.author = author;
            this.copy = copy;
            this.reading = reading;
        }

        private SummaryBuilder rated(int stars) {
            this.rating = stars;
            return this;
        }

        private SummaryBuilder colored(CoverColor... coverColors) {
            this.colors = List.of(coverColors);
            return this;
        }

        private SummaryBuilder bound(Binding bookBinding) {
            this.binding = bookBinding;
            return this;
        }

        private SummaryBuilder writtenIn(String languageCode) {
            this.language = languageCode;
            return this;
        }

        private SummaryBuilder favorite() {
            this.favorite = true;
            return this;
        }

        private SummaryBuilder addedOnDay(int day) {
            this.added = Instant.parse("2026-11-01T10:00:00Z").plusSeconds(86_400L * day);
            return this;
        }

        private BookSummary build() {
            EditionView edition = new EditionView(null, null, null, null, binding, language, null, false);
            DetailsView details = new DetailsView(List.of(), null, rating, favorite, colors, edition);
            AuthorsView authors = author.isEmpty()
                    ? new AuthorsView(Authorship.UNKNOWN, List.of())
                    : new AuthorsView(Authorship.NAMED, List.of(author));
            CopyView copyView = new CopyView(copy, null, null);
            ReadingView readingView = new ReadingView(reading, null);
            RecordTimes times = new RecordTimes(added, added);
            return new BookSummary(UUID.randomUUID(), title, authors, details, copyView, readingView, null, times);
        }
    }
}
