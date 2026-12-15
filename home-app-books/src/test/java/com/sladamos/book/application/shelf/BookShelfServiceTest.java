package com.sladamos.book.application.shelf;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.application.query.AuthorsView;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.CoverLook;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.application.query.SeriesPlacementView;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookShelfServiceTest {

    private final BookSummary zemsta = book("Zemsta", "Aleksander Fredro", CopyStatus.ON_SHELF, ReadingStatus.FINISHED)
            .rated(3)
            .colored("#b3262d")
            .bound(Binding.HARDCOVER)
            .writtenIn("pl")
            .withIsbn("9788375780598")
            .addedOnDay(1)
            .build();
    private final BookSummary lalka = book("Lalka", "Bolesław Prus", CopyStatus.LENT_TO, ReadingStatus.NOT_READ)
            .rated(5)
            .favorite()
            .colored("#1d2f6b")
            .bound(Binding.PAPERBACK)
            .writtenIn("pl")
            .addedOnDay(2)
            .build();
    private final BookSummary lodz = book("Łódź", "Ewa Ąbacka", CopyStatus.WISHLIST, ReadingStatus.NOT_READ)
            .colored("#1f1f23")
            .writtenIn("en")
            .addedOnDay(3)
            .build();
    private final BookSummary diuna = book("Diuna", "Frank Herbert", CopyStatus.BORROWED_FROM, ReadingStatus.READING)
            .rated(4)
            .favorite()
            .colored("#3a6fd8")
            .bound(Binding.PAPERBACK)
            .addedOnDay(4)
            .build();
    private final BookSummary emancypantki = book(
                    "Emancypantki", "Bolesław Prus", CopyStatus.RETURNED_TO_OWNER, ReadingStatus.READING)
            .addedOnDay(5)
            .build();

    private final TrashedBook trashed =
            new TrashedBook(UUID.randomUUID(), "Stara", new AuthorsView(Authorship.NAMED, List.of("Ktoś")), null, null);

    private final BookShelfService bookShelfService = new BookShelfService(
            new ShelfBookQueries(List.of(zemsta, lalka, lodz, diuna, emancypantki), List.of(trashed)));

    @Test
    void offersOnlyTheFilterValuesOfBooksInTheLibrary() {
        ShelfFilterOptions options = bookShelfService.filterOptions();

        assertThat(options.colors())
                .containsExactly(
                        PaletteColor.BLACK,
                        PaletteColor.RED,
                        PaletteColor.PURPLE,
                        PaletteColor.DARK_BLUE,
                        PaletteColor.BLUE);
        assertThat(options.bindings()).containsExactly(Binding.PAPERBACK, Binding.HARDCOVER);
        assertThat(options.languages()).containsExactly("pl", "en");
    }

    @Test
    void offersTheColourFamilyOfALightShade() {
        BookSummary meadow = book("Łąka", "Ktoś", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .colored("#86bd45")
                .build();
        BookShelfService meadowShelf = new BookShelfService(new ShelfBookQueries(List.of(meadow), List.of()));

        ShelfFilterOptions options = meadowShelf.filterOptions();

        assertThat(options.colors()).containsExactly(PaletteColor.GREEN, PaletteColor.LIGHT_GREEN);
        assertThat(options.bindings()).isEmpty();
        assertThat(options.languages()).isEmpty();
    }

    @Test
    void offersNoFilterValuesForAnEmptyLibrary() {
        BookShelfService emptyShelf = new BookShelfService(new ShelfBookQueries(List.of(), List.of()));

        ShelfFilterOptions options = emptyShelf.filterOptions();

        assertThat(options.colors()).isEmpty();
        assertThat(options.bindings()).isEmpty();
        assertThat(options.languages()).isEmpty();
    }

    private SummaryBuilder book(String title, String author, CopyStatus copy, ReadingStatus reading) {
        return new SummaryBuilder(title, author, copy, reading);
    }

    private List<String> titlesOf(BookShelfPage page) {
        return page.entries().stream()
                .map(entry -> entry.series() == null
                        ? entry.book().title()
                        : entry.series().name())
                .toList();
    }

    private List<String> titlesOn(BookShelf shelf, String text, BookShelfSort sort) {
        BookShelfFilter filter = new BookShelfFilter(shelf, null, text, null, null, null, null);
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
    }

    @Test
    void shouldShowEveryBookExceptTheWishlist() {
        assertThat(titlesOn(BookShelf.EXCEPT_WISHLIST, "", BookShelfSort.TITLE))
                .containsExactly("Diuna", "Emancypantki", "Lalka", "Zemsta");
    }

    @Test
    void shouldCountBooksBeingReadAmongTheUnfinishedOnes() {
        assertThat(titlesRead(BookShelf.ALL, ReadingShelf.NOT_FINISHED))
                .containsExactly("Diuna", "Emancypantki", "Lalka", "Łódź");
        assertThat(titlesRead(BookShelf.EXCEPT_WISHLIST, ReadingShelf.NOT_FINISHED))
                .containsExactly("Diuna", "Emancypantki", "Lalka");
        assertThat(titlesRead(BookShelf.EXCEPT_WISHLIST, ReadingShelf.FINISHED)).containsExactly("Zemsta");
    }

    @Test
    void shouldShowOnlyBooksWithChosenReadingOnTheChosenShelf() {
        assertThat(titlesRead(BookShelf.ALL, ReadingShelf.READING)).containsExactly("Diuna", "Emancypantki");
        assertThat(titlesRead(BookShelf.ALL, ReadingShelf.FINISHED)).containsExactly("Zemsta");
        assertThat(titlesRead(BookShelf.ALL, ReadingShelf.NOT_READ)).containsExactly("Lalka", "Łódź");
        assertThat(titlesRead(BookShelf.ALL, ReadingShelf.FAVORITE)).containsExactly("Diuna", "Lalka");
        assertThat(titlesRead(BookShelf.BORROWED_FROM, ReadingShelf.READING)).containsExactly("Diuna");
        assertThat(titlesRead(BookShelf.ON_SHELF, ReadingShelf.READING)).isEmpty();
    }

    private List<String> titlesRead(BookShelf shelf, ReadingShelf reading) {
        BookShelfFilter filter = new BookShelfFilter(shelf, reading, "", null, null, null, null);
        BookShelfPageQuery query = new BookShelfPageQuery(filter, BookShelfSort.TITLE, 0, 50);
        BookShelfPage page = bookShelfService.page(query);
        return titlesOf(page);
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
        assertThat(beyond.entries()).isEmpty();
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
                        new ShelfCount(BookShelf.EXCEPT_WISHLIST, 4));
        assertThat(shelves.readingCounts())
                .containsExactly(
                        new ReadingCount(ReadingShelf.FINISHED, 1), new ReadingCount(ReadingShelf.NOT_FINISHED, 3));
        assertThat(shelves.currentlyReading()).containsExactly(diuna, emancypantki);
        assertThat(shelves.trashedBooks()).isEqualTo(1);
        assertThat(shelves.incompleteBooks())
                .extracting(IncompleteBook::title)
                .containsExactly("Diuna", "Emancypantki", "Lalka", "Łódź", "Zemsta");
        assertThat(shelves.incompleteBooks().getFirst().missing()).contains(MissingData.ISBN, MissingData.COVER);
        assertThat(shelves.incompleteBooks().getFirst().cover())
                .isEqualTo(new CoverLook("Frank Herbert", "#3a6fd8", null, null));
        assertThat(shelves.incompleteBooks().getLast().missing()).doesNotContain(MissingData.ISBN);
    }

    @Test
    void shouldFindColorTogetherWithItsShades() {
        BookShelfFilter blue = new BookShelfFilter(BookShelf.ALL, null, "", PaletteColor.BLUE, null, null, null);
        BookShelfFilter darkBlue =
                new BookShelfFilter(BookShelf.ALL, null, "", PaletteColor.DARK_BLUE, null, null, null);

        assertThat(titlesMatching(blue, BookShelfSort.TITLE)).containsExactly("Diuna", "Lalka");
        assertThat(titlesMatching(darkBlue, BookShelfSort.TITLE)).containsExactly("Lalka");
    }

    @Test
    void shouldFilterByBindingAndLanguage() {
        BookShelfFilter hardcover = new BookShelfFilter(BookShelf.ALL, null, "", null, Binding.HARDCOVER, null, null);
        BookShelfFilter polish = new BookShelfFilter(BookShelf.ALL, null, "", null, null, new Language("pl"), null);
        BookShelfFilter polishPaperback =
                new BookShelfFilter(BookShelf.ALL, null, "", null, Binding.PAPERBACK, new Language("pl"), null);

        assertThat(titlesMatching(hardcover, BookShelfSort.TITLE)).containsExactly("Zemsta");
        assertThat(titlesMatching(polish, BookShelfSort.TITLE)).containsExactly("Lalka", "Zemsta");
        assertThat(titlesMatching(polishPaperback, BookShelfSort.TITLE)).containsExactly("Lalka");
    }

    @Test
    void shouldSortByColorInPaletteOrder() {
        assertThat(titlesOn(BookShelf.ALL, "", BookShelfSort.COLORS))
                .containsExactly("Łódź", "Zemsta", "Emancypantki", "Lalka", "Diuna");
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
    void shouldListSeriesInReadingOrderWhateverTheSort() {
        UUID witcher = UUID.randomUUID();
        BookSummary lastWish = book(
                        "Ostatnie życzenie", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.PART, 1, null)
                .build();
        BookSummary bloodTwo = book("Krew elfów II", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.PART, 2, 2)
                .build();
        BookSummary bloodOne = book("Krew elfów I", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.PART, 2, 1)
                .build();
        BookSummary prequel = book("Sezon burz", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.EXTRA_BEFORE_FIRST, null, null)
                .build();
        BookSummary between = book("Coś się kończy", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.EXTRA_AFTER_PART, 1, null)
                .build();
        BookSummary atEnd = book("Rozdroże kruków", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.EXTRA_AT_END, null, null)
                .build();
        BookSummary loose = book("Opowiadania", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.UNNUMBERED, null, null)
                .build();
        BookShelfService seriesShelfService = new BookShelfService(new ShelfBookQueries(
                List.of(loose, atEnd, bloodTwo, zemsta, between, bloodOne, lastWish, prequel), List.of()));
        BookShelfFilter inWitcher =
                new BookShelfFilter(BookShelf.ALL, null, "", null, null, null, new SeriesId(witcher));
        BookShelfPageQuery query = new BookShelfPageQuery(inWitcher, BookShelfSort.RATING, 0, 12);

        BookShelfPage page = seriesShelfService.page(query);

        assertThat(titlesOf(page))
                .containsExactly(
                        "Sezon burz",
                        "Ostatnie życzenie",
                        "Coś się kończy",
                        "Krew elfów I",
                        "Krew elfów II",
                        "Rozdroże kruków",
                        "Opowiadania");
    }

    @Test
    void shouldNameEveryAuthorOfStackedSeries() {
        UUID strangerThings = UUID.randomUUID();
        BookSummary suspicious = book("Podejrzani", "Gwenda Bond", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(strangerThings, SeriesSlot.PART, 1, null)
                .named("Stranger Things")
                .build();
        BookSummary runaway = book("Uciekinierka", "Brenna Yovanoff", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(strangerThings, SeriesSlot.PART, 2, null)
                .named("Stranger Things")
                .build();
        BookSummary darkness = book("Ciemność", "Adam Christopher", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(strangerThings, SeriesSlot.PART, 3, null)
                .named("Stranger Things")
                .build();
        BookShelfService stackingService =
                new BookShelfService(new ShelfBookQueries(List.of(runaway, darkness, suspicious), List.of()));

        BookShelfPageQuery query =
                new BookShelfPageQuery(new BookShelfFilter(BookShelf.ALL), BookShelfSort.TITLE, 0, 12);
        BookShelfPage page = stackingService.page(query);
        SeriesStack stack = page.entries().getFirst().series();

        assertThat(stack.authors()).containsExactly("Gwenda Bond", "Brenna Yovanoff", "Adam Christopher");
    }

    @Test
    void shouldStackBooksOfOneSeriesIntoOneEntryUnlessShowingTheSeries() {
        UUID witcher = UUID.randomUUID();
        BookSummary sword = book(
                        "Miecz przeznaczenia", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.FINISHED)
                .rated(5)
                .inSeries(witcher, SeriesSlot.PART, 2, null)
                .build();
        BookSummary lastWish = book(
                        "Ostatnie życzenie", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.FINISHED)
                .inSeries(witcher, SeriesSlot.PART, 1, null)
                .build();
        BookSummary blood = book("Krew elfów", "Andrzej Sapkowski", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(witcher, SeriesSlot.PART, 3, null)
                .build();
        BookSummary alone = book("Diuna", "Frank Herbert", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                .inSeries(UUID.randomUUID(), SeriesSlot.PART, 1, null)
                .named("Kroniki Diuny")
                .build();
        BookShelfService stackingService =
                new BookShelfService(new ShelfBookQueries(List.of(sword, zemsta, lastWish, alone, blood), List.of()));
        BookShelfFilter all = new BookShelfFilter(BookShelf.ALL);
        BookShelfFilter byBook = new BookShelfFilter(BookShelf.ALL, null, "krew", null, null, null, null);
        BookShelfFilter bySeriesName = new BookShelfFilter(BookShelf.ALL, null, "wiedź", null, null, null, null);
        BookShelfFilter inSeries =
                new BookShelfFilter(BookShelf.ALL, null, "krew", null, null, null, new SeriesId(witcher));

        BookShelfPage byTitle = stackingService.page(new BookShelfPageQuery(all, BookShelfSort.TITLE, 0, 12));
        BookShelfPage byRating = stackingService.page(new BookShelfPageQuery(all, BookShelfSort.RATING, 0, 2));
        BookShelfPage foundByBook = stackingService.page(new BookShelfPageQuery(byBook, BookShelfSort.TITLE, 0, 12));
        BookShelfPage foundBySeriesName =
                stackingService.page(new BookShelfPageQuery(bySeriesName, BookShelfSort.TITLE, 0, 12));
        BookShelfPage foundInSeries =
                stackingService.page(new BookShelfPageQuery(inSeries, BookShelfSort.TITLE, 0, 12));

        assertThat(titlesOf(byTitle)).containsExactly("Diuna", "Wiedźmin", "Zemsta");
        assertThat(byTitle.totalBooks()).isEqualTo(5);
        SeriesStack stack = byTitle.entries().get(1).series();
        assertThat(stack.id()).isEqualTo(witcher);
        assertThat(stack.books()).isEqualTo(3);
        assertThat(stack.finishedBooks()).isEqualTo(2);
        assertThat(stack.firstBooks()).containsExactly(lastWish, sword, blood);
        assertThat(stack.authors()).containsExactly("Andrzej Sapkowski");
        assertThat(titlesOf(byRating)).containsExactly("Wiedźmin", "Zemsta");
        assertThat(byRating.totalPages()).isEqualTo(2);
        assertThat(titlesOf(foundByBook)).containsExactly("Wiedźmin");
        assertThat(foundByBook.totalBooks()).isEqualTo(3);
        assertThat(titlesOf(foundBySeriesName)).containsExactly("Wiedźmin");
        assertThat(titlesOf(foundInSeries)).containsExactly("Krew elfów");
    }

    @Test
    void shouldListEveryPublisherOnceInPolishOrder() {
        List<BookSummary> books = List.of(
                book("A", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("Znak")
                        .build(),
                book("B", "X", CopyStatus.WISHLIST, ReadingStatus.NOT_READ)
                        .publishedBy("Świat Książki")
                        .build(),
                book("C", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("Albatros")
                        .build(),
                book("D", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("Sonia Draga")
                        .build());
        BookShelfService shelfService = new BookShelfService(new ShelfBookQueries(books, List.of()));

        assertThat(shelfService.publishers()).containsExactly("Albatros", "Sonia Draga", "Świat Książki", "Znak");
    }

    @Test
    void shouldSkipBooksWithoutAPublisher() {
        List<BookSummary> books = List.of(
                book("A", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("MAG")
                        .build(),
                book("B", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("  ")
                        .build(),
                book("C", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ).build());
        BookShelfService shelfService = new BookShelfService(new ShelfBookQueries(books, List.of()));

        assertThat(shelfService.publishers()).containsExactly("MAG");
    }

    @Test
    void shouldOfferOnePublisherWrittenDifferentlyInItsMostCommonSpelling() {
        List<BookSummary> books = List.of(
                book("A", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("superNOWA")
                        .build(),
                book("B", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("SuperNowa ")
                        .build(),
                book("C", "X", CopyStatus.ON_SHELF, ReadingStatus.NOT_READ)
                        .publishedBy("superNOWA")
                        .build());
        BookShelfService shelfService = new BookShelfService(new ShelfBookQueries(books, List.of()));

        assertThat(shelfService.publishers()).containsExactly("superNOWA");
    }

    @Test
    void shouldAnswerEmptyShelfWithNoPages() {
        BookShelfService emptyShelfService = new BookShelfService(new ShelfBookQueries(List.of(), List.of()));
        BookShelfPageQuery query =
                new BookShelfPageQuery(new BookShelfFilter(BookShelf.ALL), BookShelfSort.TITLE, 0, 12);

        BookShelfPage page = emptyShelfService.page(query);
        BookShelvesView shelves = emptyShelfService.shelves();

        assertThat(page.entries()).isEmpty();
        assertThat(page.totalPages()).isZero();
        assertThat(shelves.currentlyReading()).isEmpty();
        assertThat(shelves.readingCounts())
                .containsExactly(
                        new ReadingCount(ReadingShelf.FINISHED, 0), new ReadingCount(ReadingShelf.NOT_FINISHED, 0));
        assertThat(emptyShelfService.publishers()).isEmpty();
    }

    @Test
    void shouldLeaveWishedBooksOutOfTheReadingCountsEvenWhenRead() {
        BookSummary wishedButRead = book("Solaris", "Stanisław Lem", CopyStatus.WISHLIST, ReadingStatus.FINISHED)
                .build();
        BookShelfService shelfService =
                new BookShelfService(new ShelfBookQueries(List.of(zemsta, wishedButRead), List.of()));

        BookShelvesView shelves = shelfService.shelves();

        assertThat(shelves.readingCounts())
                .containsExactly(
                        new ReadingCount(ReadingShelf.FINISHED, 1), new ReadingCount(ReadingShelf.NOT_FINISHED, 0));
    }

    private static final class SummaryBuilder {

        private final String title;
        private final String author;
        private final CopyStatus copy;
        private final ReadingStatus reading;
        private Integer rating;
        private boolean favorite;
        private String color = CoverColor.DEFAULT.value();
        private Binding binding;
        private String language;
        private Instant added = Instant.EPOCH;
        private SeriesPlacementView series;
        private Integer volume;
        private String isbn;
        private String publisher;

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

        private SummaryBuilder colored(String hexColor) {
            this.color = hexColor;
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

        private SummaryBuilder inSeries(UUID seriesId, SeriesSlot slot, Integer part, Integer volume) {
            this.volume = volume;
            this.series = new SeriesPlacementView(seriesId, "Wiedźmin", slot, part, null);
            return this;
        }

        private SummaryBuilder named(String seriesName) {
            this.series =
                    new SeriesPlacementView(series.id(), seriesName, series.slot(), series.part(), series.order());
            return this;
        }

        private SummaryBuilder withIsbn(String editionIsbn) {
            this.isbn = editionIsbn;
            return this;
        }

        private SummaryBuilder publishedBy(String bookPublisher) {
            this.publisher = bookPublisher;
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
            EditionView edition = new EditionView(
                    isbn, publisher, null, null, binding, language, null, false, volume, volume == null ? null : 2);
            DetailsView details = new DetailsView(List.of(), null, rating, favorite, color, edition, series);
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
