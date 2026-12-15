package com.sladamos.book.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.copy.CopyBorrowedFrom;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyLentTo;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyOnWishlist;
import com.sladamos.book.domain.copy.CopyReturnedToOwner;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Authorship;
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
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingFinished;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class BookTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private final Person jan = new Person("Jan");
    private final BookId id = new BookId(UUID.randomUUID());

    private Book dune() {
        return new Book(
                id, new InitialBookState(new Title("Dune"), new Authors(Set.of(new AuthorName("Frank Herbert")))));
    }

    @Test
    void shouldStartOnShelfAndNotRead() {
        Book book = dune();

        assertThat(book.copy().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(book.reading().status()).isEqualTo(ReadingStatus.NOT_READ);
        assertThat(book.isFavorite()).isFalse();
        assertThat(book.genres()).isEmpty();
        assertThat(book.rating()).isEmpty();
    }

    @Test
    void shouldRequireAtLeastOneAuthor() {
        assertThatThrownBy(() -> new Book(id, new InitialBookState(new Title("Dune"), new Authors(Set.of()))))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.authors.required");
        assertThatThrownBy(() -> dune().changeAuthors(null)).isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldRequireIdAndTitle() {
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"));

        assertThatThrownBy(() -> new Book(null, new InitialBookState(new Title("Dune"), new Authors(authors))))
                .isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new Book(id, new InitialBookState(null, new Authors(authors))))
                .isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldIgnoreDuplicateAuthorsDifferingInCaseAndSpaces() {
        Book book = dune();

        book.changeAuthors(new Authors(Set.of(new AuthorName("Frank Herbert"), new AuthorName("Brian Herbert"))));

        assertThat(book.authors().names())
                .containsExactlyInAnyOrder(new AuthorName("frank  herbert"), new AuthorName("Brian Herbert"));
    }

    @Test
    void shouldKeepReadDateWhenBookIsLent() {
        Book book = dune();
        ReadDate date = new ReadDate(LocalDate.parse("2026-01-10"), clock);
        book.finishReading(date);

        book.lendTo(jan, november25);

        assertThat(book.reading().finishedOn()).contains(date);
        assertThat(book.copy().person()).contains(jan);
    }

    @Test
    void shouldReachTargetCopyStateOnceAndIgnoreRepeats() {
        Book book = dune();

        book.changeCopy(new CopyLentTo(jan, november25));
        book.changeCopy(new CopyLentTo(jan, november25));
        book.changeCopy(new CopyOnShelf());
        book.changeCopy(new CopyOnShelf());

        assertThat(book.pullEvents())
                .containsExactly(
                        new BookEvent.BookLent(id, jan, november25), new BookEvent.BookReturnedByBorrower(id, jan));
        assertThatThrownBy(() -> book.changeCopy(new CopyOnWishlist()))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.copy.wishlist.notReachable");
    }

    @Test
    void shouldCorrectPersonAndDateWithoutAnotherTransition() {
        Book book = dune();
        CopyDate november20 = new CopyDate(LocalDate.parse("2026-11-20"), clock);
        Person anna = new Person("Anna");
        book.changeCopy(new CopyLentTo(jan, november25));
        book.pullEvents();

        book.changeCopy(new CopyLentTo(anna, november20));

        assertThat(book.copy()).isEqualTo(new CopyLentTo(anna, november20));
        assertThat(book.pullEvents()).isEmpty();
    }

    @Test
    void shouldNotCorrectCopyInTrash() {
        Book book = dune();
        book.changeCopy(new CopyLentTo(jan, november25));
        book.moveToTrash(clock.instant());

        assertThatThrownBy(() -> book.changeCopy(new CopyLentTo(new Person("Anna"), november25)))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.trash.locked");
    }

    @Test
    void shouldReachTargetReadingStateOnceAndIgnoreRepeats() {
        Book book = dune();
        ReadDate finishedOn = new ReadDate(LocalDate.parse("2026-11-10"), clock);

        book.changeReading(new ReadingFinished(finishedOn));
        book.changeReading(new ReadingFinished(finishedOn));

        assertThat(book.reading().finishedOn()).contains(finishedOn);
        assertThat(book.pullEvents()).containsExactly(new BookEvent.ReadingFinished(id, finishedOn));
    }

    @Test
    void shouldRecordEventsForLendingAndReturning() {
        Book book = dune();

        book.lendTo(jan, november25);
        book.returnFromBorrower();

        assertThat(book.pullEvents())
                .containsExactly(
                        new BookEvent.BookLent(id, jan, november25), new BookEvent.BookReturnedByBorrower(id, jan));
        assertThat(book.pullEvents()).isEmpty();
    }

    @Test
    void shouldKeepReadingAndRatingOfBorrowedBookGivenBackToOwner() {
        Book book = new Book(
                id,
                new InitialBookState(
                        new Title("Dune"),
                        new Authors(Set.of(new AuthorName("Frank Herbert"))),
                        new CopyBorrowedFrom(jan, november25),
                        new NotRead()));
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-10"), clock);
        CopyDate copySince = new CopyDate(LocalDate.parse("2026-11-20"), clock);

        book.finishReading(readOn);
        book.rate(new Rating(5));
        book.giveBackToOwner(copySince);

        assertThat(book.copy()).isEqualTo(new CopyReturnedToOwner(jan, copySince));
        assertThat(book.reading().finishedOn()).contains(readOn);
        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.pullEvents())
                .containsExactly(
                        new BookEvent.ReadingFinished(id, readOn),
                        new BookEvent.BookGivenBackToOwner(id, jan, copySince));
    }

    @Test
    void shouldBorrowWishedBook() {
        Book book = new Book(
                id,
                new InitialBookState(
                        new Title("Dune"),
                        new Authors(Set.of(new AuthorName("Frank Herbert"))),
                        new CopyOnWishlist(),
                        new NotRead()));

        book.borrowFrom(jan, november25);

        assertThat(book.copy()).isEqualTo(new CopyBorrowedFrom(jan, november25));
        assertThat(book.pullEvents()).containsExactly(new BookEvent.BookBorrowed(id, jan, november25));
    }

    @Test
    void shouldPutWishedBookOnShelfWhenAcquired() {
        Book book = new Book(
                id,
                new InitialBookState(
                        new Title("Dune"),
                        new Authors(Set.of(new AuthorName("Frank Herbert"))),
                        new CopyOnWishlist(),
                        new NotRead()));

        book.acquire();

        assertThat(book.copy().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(book.pullEvents()).containsExactly(new BookEvent.BookAcquired(id));
    }

    @Test
    void shouldRequireInitialCopy() {
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"));

        assertThatThrownBy(() -> new Book(
                        id, new InitialBookState(new Title("Dune"), new Authors(authors), null, new NotRead())))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.copy");
    }

    @Test
    void shouldNotRecordEventWhenTransitionIsRejected() {
        Book book = dune();

        assertThatThrownBy(book::returnFromBorrower).isInstanceOf(BookRuleViolationException.class);
        assertThat(book.pullEvents()).isEmpty();
        assertThat(book.copy().status()).isEqualTo(CopyStatus.ON_SHELF);
    }

    @Test
    void shouldRecordFinishedReading() {
        Book book = dune();
        ReadDate date = new ReadDate(LocalDate.parse("2026-01-10"), clock);

        book.startReading();
        book.finishReading(date);

        assertThat(book.reading().status()).isEqualTo(ReadingStatus.FINISHED);
        assertThat(book.pullEvents()).containsExactly(new BookEvent.ReadingFinished(id, date));
    }

    @Test
    void shouldChangeOptionalDetails() {
        Book book = dune();

        Edition edition = new Edition(
                new Isbn("9780441172719"),
                new Publisher("Rebis"),
                new PublicationDate(2007),
                Binding.HARDCOVER,
                new Language("pl"),
                new PageCount(412),
                true,
                null);

        book.rate(new Rating(5));
        book.changeEdition(edition);
        book.describe(new Description("Desert planet"));
        book.changeGenres(Set.of(new Genre("Sci-Fi")));
        book.markFavorite();

        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.edition()).isEqualTo(edition);
        assertThat(book.description()).contains(new Description("Desert planet"));
        assertThat(book.genres()).containsExactly(new Genre("sci-fi"));
        assertThat(book.isFavorite()).isTrue();
    }

    @Test
    void shouldKeepItsPlaceAmongUnnumberedBooksUntilMovedElsewhere() {
        Book book = dune();
        SeriesId duneSeries = new SeriesId(UUID.randomUUID());
        SeriesPosition third = new SeriesPosition(SeriesSlot.UNNUMBERED, null, 3);
        book.placeInSeries(new SeriesPlacement(duneSeries, third));

        book.placeInSeries(new SeriesPlacement(duneSeries, new SeriesPosition(SeriesSlot.UNNUMBERED)));
        SeriesPosition kept = book.series().orElseThrow().position();
        SeriesId otherSeries = new SeriesId(UUID.randomUUID());
        book.placeInSeries(new SeriesPlacement(otherSeries, new SeriesPosition(SeriesSlot.UNNUMBERED)));
        SeriesPosition elsewhere = book.series().orElseThrow().position();

        assertThat(kept).isEqualTo(third);
        assertThat(elsewhere).isEqualTo(new SeriesPosition(SeriesSlot.UNNUMBERED));
    }

    @Test
    void shouldClearOptionalDetails() {
        Book book = dune();
        book.rate(new Rating(4));
        book.markFavorite();

        book.rate(null);
        book.changeGenres(null);
        book.unmarkFavorite();

        assertThat(book.rating()).isEmpty();
        assertThat(book.genres()).isEmpty();
        assertThat(book.isFavorite()).isFalse();
    }

    @Test
    void shouldBeIdentifiedById() {
        Book same =
                new Book(id, new InitialBookState(new Title("Other"), new Authors(Set.of(new AuthorName("Someone")))));

        assertThat(dune()).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(dune())
                .isNotEqualTo(new Book(
                        new BookId(UUID.randomUUID()), new InitialBookState(new Title("Dune"), dune().authors())));
    }

    @Test
    void shouldNotEqualOtherTypesAndPrintIdAndTitle() {
        Book book = dune();

        assertThat(book).isNotEqualTo(id);
        assertThat(book).hasToString("Book[id=" + id.value() + ", title=Dune]");
    }

    @Test
    void shouldExposeIdentityAndResetReading() {
        Book book = dune();
        book.startReading();

        book.resetReading();

        assertThat(book.id()).isEqualTo(id);
        assertThat(book.title()).isEqualTo(new Title("Dune"));
        assertThat(book.reading().status()).isEqualTo(ReadingStatus.NOT_READ);
    }

    @Test
    void shouldChangeAndRemoveCover() {
        Book book = dune();
        CoverId cover = new CoverId(UUID.randomUUID());

        book.changeCover(cover);
        assertThat(book.cover()).contains(cover);

        book.removeCover();
        assertThat(book.cover()).isEmpty();
    }

    @Test
    void shouldStartWithPurpleCoverAndRecolorIt() {
        Book book = dune();

        assertThat(book.coverColor()).isEqualTo(PaletteColor.PURPLE.color());

        book.recolorCover(PaletteColor.BLUE.color());

        assertThat(book.coverColor()).isEqualTo(PaletteColor.BLUE.color());
        assertThat(book.snapshot().details().coverColor()).isEqualTo(PaletteColor.BLUE.color());
    }

    @Test
    void shouldRequireCoverColorWhenRecoloring() {
        assertThatThrownBy(() -> dune().recolorCover(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.coverColor");
    }

    @Test
    void shouldStartWithUnknownEdition() {
        assertThat(dune().edition()).isEqualTo(Edition.UNKNOWN);
    }

    @Test
    void shouldRequireEditionWhenChangingIt() {
        assertThatThrownBy(() -> dune().changeEdition(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.edition");
    }

    @Test
    void shouldAcceptUnknownAuthorWithoutNames() {
        Book book = dune();

        book.changeAuthors(new Authors(Authorship.UNKNOWN));

        assertThat(book.authors().authorship()).isEqualTo(Authorship.UNKNOWN);
        assertThat(book.authors().names()).isEmpty();
    }

    @Test
    void shouldRequireCoverWhenChangingIt() {
        assertThatThrownBy(() -> dune().changeCover(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.cover");
        assertThatThrownBy(() -> new CoverId(null)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldMoveToTrashAndRestore() {
        Book book = dune();
        Instant now = clock.instant();

        book.moveToTrash(now);

        assertThat(book.isInTrash()).isTrue();
        assertThat(book.trashedAt()).contains(now);
        assertThat(book.purgeDueAt()).contains(now.plus(Duration.ofDays(7)));
        assertThat(book.isDueForPurge(now.plus(Duration.ofDays(7)).minusSeconds(1)))
                .isFalse();
        assertThat(book.isDueForPurge(now.plus(Duration.ofDays(7)))).isTrue();

        book.restore();

        assertThat(book.isInTrash()).isFalse();
        assertThat(book.trashedAt()).isEmpty();
        assertThat(book.purgeDueAt()).isEmpty();
        assertThat(book.isDueForPurge(now.plus(Duration.ofDays(30)))).isFalse();
    }

    @Test
    void shouldRejectInvalidTrashOperations() {
        Book book = dune();

        assertThatThrownBy(book::restore)
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.trash.notInTrash");
        assertThatThrownBy(() -> book.moveToTrash(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.trashedAt");
        book.moveToTrash(clock.instant());
        assertThatThrownBy(() -> book.moveToTrash(clock.instant()))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.trash.locked");
    }

    Stream<Consumer<Book>> changes() {
        Person ola = new Person("Ola");
        Set<AuthorName> authors = Set.of(new AuthorName("Brian Herbert"));
        return Stream.of(
                book -> book.retitle(new Title("Diuna")),
                book -> book.changeAuthors(new Authors(authors)),
                book -> book.changeGenres(Set.of()),
                book -> book.changeEdition(Edition.UNKNOWN),
                book -> book.describe(null),
                book -> book.rate(null),
                Book::markFavorite,
                Book::unmarkFavorite,
                book -> book.changeCover(new CoverId(UUID.randomUUID())),
                Book::removeCover,
                book -> book.recolorCover(CoverColor.DEFAULT),
                book -> book.lendTo(ola, november25),
                Book::returnFromBorrower,
                book -> book.borrowFrom(ola, november25),
                book -> book.giveBackToOwner(new CopyDate(LocalDate.parse("2026-11-20"), clock)),
                Book::acquire,
                Book::startReading,
                book -> book.finishReading(new ReadDate(LocalDate.parse("2026-11-20"), clock)),
                Book::resetReading,
                book -> book.duplicateAs(new BookId(UUID.randomUUID()), new Title("Dune (1)")));
    }

    @ParameterizedTest
    @MethodSource("changes")
    void shouldNotChangeBookInTrash(Consumer<Book> change) {
        Book book = dune();
        book.moveToTrash(clock.instant());

        assertThatThrownBy(() -> change.accept(book))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.trash.locked");
    }

    @Test
    void shouldFinishReadingWithoutDateAndAddDateLater() {
        Book book = dune();
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-10"), clock);

        book.finishReading(null);
        assertThat(book.reading().status()).isEqualTo(ReadingStatus.FINISHED);
        assertThat(book.reading().finishedOn()).isEmpty();

        book.finishReading(readOn);
        assertThat(book.reading().finishedOn()).contains(readOn);
    }

    @Test
    void shouldStartWithGivenReadingState() {
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"));
        Book book = new Book(
                id,
                new InitialBookState(
                        new Title("Dune"), new Authors(authors), new CopyOnShelf(), new ReadingFinished()));

        assertThat(book.reading()).isEqualTo(new ReadingFinished());
        assertThat(book.pullEvents()).isEmpty();
        assertThatThrownBy(() -> new Book(
                        id, new InitialBookState(new Title("Dune"), new Authors(authors), new CopyOnShelf(), null)))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.reading");
    }

    @Test
    void shouldRestoreFromSnapshotWithoutEvents() {
        CopyDate copySince = new CopyDate(LocalDate.parse("2026-11-20"), clock);
        BookSnapshot snapshot = new BookSnapshot(
                id,
                new Title("Dune"),
                new Authors(Set.of(new AuthorName("Frank Herbert"))),
                new BookDetails(
                        Set.of(new Genre("Science Fiction")),
                        new Description("Pustynna planeta"),
                        new Rating(5),
                        true,
                        PaletteColor.DARK_GREEN.color(),
                        new Edition(
                                new Isbn("9780441172719"),
                                new Publisher("Rebis"),
                                new PublicationDate(LocalDate.parse("2007-03-14")),
                                Binding.PAPERBACK,
                                new Language("pl"),
                                new PageCount(600),
                                false,
                                null),
                        null),
                new CoverId(UUID.randomUUID()),
                new CopyReturnedToOwner(jan, copySince),
                new ReadingFinished(),
                clock.instant());

        Book book = new Book(snapshot);

        assertThat(book.snapshot()).isEqualTo(snapshot);
        assertThat(book.isInTrash()).isTrue();
        assertThat(book.pullEvents()).isEmpty();
    }
}
