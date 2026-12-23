package com.sladamos.book.application.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.series.EmptySeriesCleanupService;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.copy.CopyBorrowedFrom;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyLentTo;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyOnWishlist;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.PaletteColor;
import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookCatalogServiceTest {

    private final Clock november25Clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);

    private final CopyDate november25 = new CopyDate(LocalDate.parse("2026-11-25"), november25Clock);

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();
    private final InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();
    private final BookCatalogService bookCatalogService = new BookCatalogService(
            bookRepository,
            coverStorage,
            new BookDuplicationService(bookRepository, coverStorage),
            seriesRepository,
            new EmptySeriesCleanupService(seriesRepository, bookRepository));
    private final Authors herbert = new Authors(Set.of(new AuthorName("Frank Herbert")));
    private final CoverColor darkGreen = PaletteColor.DARK_GREEN.color();
    private final Edition edition = new Edition(
            new Isbn("9780441172719"),
            new Publisher("Rebis"),
            new PublicationDate(2007),
            Binding.PAPERBACK,
            new Language("pl"),
            new PageCount(600),
            false,
            null);
    private final BookDetails details = new BookDetails(
            Set.of(new Genre("Science Fiction")),
            new Description("Pustynna planeta"),
            new Rating(5),
            true,
            darkGreen,
            edition,
            null);
    private final BookDetails noDetails =
            new BookDetails(Set.of(), null, null, false, CoverColor.DEFAULT, Edition.UNKNOWN, null);

    private BookId addDune() {
        BookId id = bookRepository.nextId();
        bookCatalogService.put(
                new PutBookCommand(id, new Title("Diuna"), herbert, noDetails, new CopyOnShelf(), new NotRead(), null));
        return id;
    }

    private Book stored(BookId id) {
        return bookRepository.findById(id).orElseThrow();
    }

    @Test
    void shouldAddBookWithDetailsReadDateAndCover() {
        ReadDate readOn = new ReadDate(
                LocalDate.parse("2026-11-10"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

        BookId id = bookRepository.nextId();
        PutOutcome outcome = bookCatalogService.put(new PutBookCommand(
                id,
                new Title("Diuna"),
                herbert,
                details,
                new CopyBorrowedFrom(new Person("Jan"), november25),
                new ReadingFinished(readOn),
                new byte[] {1, 2}));

        assertThat(outcome).isEqualTo(PutOutcome.CREATED);
        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna"));
        assertThat(book.authors()).isEqualTo(herbert);
        assertThat(book.edition()).isEqualTo(edition);
        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.isFavorite()).isTrue();
        assertThat(book.copy().status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(book.reading().finishedOn()).contains(readOn);
        assertThat(coverStorage.load(book.cover().orElseThrow(), CoverVariant.FULL))
                .hasValueSatisfying(image -> assertThat(image).containsExactly(1, 2));
    }

    @Test
    void shouldAddBookWithoutOptionalData() {
        Book book = stored(addDune());

        assertThat(book.reading().status()).isEqualTo(ReadingStatus.NOT_READ);
        assertThat(book.cover()).isEmpty();
        assertThat(book.edition()).isEqualTo(Edition.UNKNOWN);
        assertThat(book.isFavorite()).isFalse();
    }

    @Test
    void shouldReplaceCatalogDataButKeepCopyAndReadingWhenPuttingExistingBook() {
        BookId id = addDune();

        PutOutcome outcome = bookCatalogService.put(new PutBookCommand(
                id,
                new Title("Diuna Mesjasz"),
                herbert,
                details,
                new CopyBorrowedFrom(new Person("Jan"), november25),
                new NotRead(),
                null));

        assertThat(outcome).isEqualTo(PutOutcome.ALREADY_EXISTED);
        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna Mesjasz"));
        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.copy().status()).isEqualTo(CopyStatus.ON_SHELF);
    }

    @Test
    void shouldPatchOnlyGivenParts() {
        BookId id = addDune();
        Authors authors = new Authors(Set.of(new AuthorName("Frank Herbert"), new AuthorName("Brian Herbert")));

        bookCatalogService.patch(new PatchBookCommand(id, new Title("Diuna Mesjasz"), authors, details, null, null));
        bookCatalogService.patch(new PatchBookCommand(id, null, null, noDetails, null, null));

        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna Mesjasz"));
        assertThat(book.authors()).isEqualTo(authors);
        assertThat(book.isFavorite()).isFalse();
        assertThat(book.rating()).isEmpty();

        bookCatalogService.patch(new PatchBookCommand(id, new Title("Diuna"), null, null, null, null));
        assertThat(stored(id).title()).isEqualTo(new Title("Diuna"));
        assertThat(stored(id).authors()).isEqualTo(authors);
    }

    @Test
    void shouldPatchDataCopyAndReadingTogether() {
        BookId id = addDune();
        Person jan = new Person("Jan");
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-20"), november25Clock);

        bookCatalogService.patch(new PatchBookCommand(
                id, null, null, details, new CopyLentTo(jan, november25), new ReadingFinished(readOn)));

        Book book = stored(id);
        assertThat(book.coverColor()).isEqualTo(darkGreen);
        assertThat(book.copy()).isEqualTo(new CopyLentTo(jan, november25));
        assertThat(book.reading()).isEqualTo(new ReadingFinished(readOn));
        assertThat(book.title()).isEqualTo(new Title("Diuna"));
    }

    @Test
    void shouldKeepCopyAndReadingWhenPatchLeavesThemOut() {
        BookId id = addDune();

        bookCatalogService.patch(new PatchBookCommand(id, new Title("Diuna Mesjasz"), null, null, null, null));

        Book book = stored(id);
        assertThat(book.copy()).isEqualTo(new CopyOnShelf());
        assertThat(book.reading()).isEqualTo(new NotRead());
    }

    @Test
    void shouldRejectUnreachableCopyAndMissingBookInPatch() {
        BookId id = addDune();
        PatchBookCommand toWishlist = new PatchBookCommand(id, null, null, null, new CopyOnWishlist(), null);
        PatchBookCommand missing =
                new PatchBookCommand(new BookId(UUID.randomUUID()), new Title("X"), null, null, null, null);

        assertThatThrownBy(() -> bookCatalogService.patch(toWishlist))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.wishlist.notReachable");
        assertThatThrownBy(() -> bookCatalogService.patch(missing)).isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void shouldReplaceCoverAndDeleteOldFile() {
        BookId id = addDune();

        bookCatalogService.changeCover(id, new byte[] {1});
        CoverId first = stored(id).cover().orElseThrow();
        bookCatalogService.changeCover(id, new byte[] {2});

        CoverId second = stored(id).cover().orElseThrow();
        assertThat(second).isNotEqualTo(first);
        assertThat(coverStorage.load(first, CoverVariant.FULL)).isEmpty();
        assertThat(coverStorage.size()).isOne();
    }

    @Test
    void shouldRemoveCoverWithFile() {
        BookId id = addDune();
        bookCatalogService.changeCover(id, new byte[] {1});

        bookCatalogService.removeCover(id);
        bookCatalogService.removeCover(id);

        assertThat(stored(id).cover()).isEmpty();
        assertThat(coverStorage.size()).isZero();
    }

    @Test
    void shouldDuplicateBookWithNumberedTitleAndOwnCover() {
        BookId id = addDune();
        bookCatalogService.changeCover(id, new byte[] {1});

        BookId firstCopy = bookRepository.nextId();
        BookId secondCopy = bookRepository.nextId();

        PutOutcome first = bookCatalogService.duplicate(new DuplicateBookCommand(id, firstCopy));
        PutOutcome repeated = bookCatalogService.duplicate(new DuplicateBookCommand(id, firstCopy));
        bookCatalogService.duplicate(new DuplicateBookCommand(firstCopy, secondCopy));

        assertThat(first).isEqualTo(PutOutcome.CREATED);
        assertThat(repeated).isEqualTo(PutOutcome.ALREADY_EXISTED);

        assertThat(stored(firstCopy).title()).isEqualTo(new Title("Diuna (1)"));
        assertThat(stored(secondCopy).title()).isEqualTo(new Title("Diuna (2)"));
        assertThat(coverStorage.size()).isEqualTo(3);
    }

    @Test
    void shouldPlaceBookOnlyInExistingSeries() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Kroniki Diuny"), Set.of());
        seriesRepository.save(dune);
        SeriesPlacement firstPart = new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 1));
        SeriesPlacement unknown =
                new SeriesPlacement(new SeriesId(UUID.randomUUID()), new SeriesPosition(SeriesSlot.UNNUMBERED));
        BookId id = addDune();

        bookCatalogService.patch(new PatchBookCommand(id, null, null, noDetails.withSeries(firstPart), null, null));

        assertThat(stored(id).series()).contains(firstPart);
        assertThatThrownBy(() -> bookCatalogService.patch(
                        new PatchBookCommand(id, null, null, noDetails.withSeries(unknown), null, null)))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.series.unknown");
        assertThat(stored(id).series()).contains(firstPart);
    }

    @Test
    void shouldRemoveTheSeriesWhenItsLastBookLeavesIt() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Kroniki Diuny"), Set.of());
        seriesRepository.save(dune);
        SeriesPlacement firstPart = new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 1));
        SeriesPlacement secondPart = new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 2));
        BookId first = addDune();
        BookId second = addDune();
        bookCatalogService.patch(new PatchBookCommand(first, null, null, noDetails.withSeries(firstPart), null, null));
        bookCatalogService.patch(
                new PatchBookCommand(second, null, null, noDetails.withSeries(secondPart), null, null));

        bookCatalogService.patch(new PatchBookCommand(first, null, null, noDetails, null, null));

        assertThat(seriesRepository.findById(dune.id())).isPresent();

        bookCatalogService.put(new PutBookCommand(
                second, new Title("Diuna"), herbert, noDetails, new CopyOnShelf(), new NotRead(), null));

        assertThat(seriesRepository.findById(dune.id())).isEmpty();
    }
}
