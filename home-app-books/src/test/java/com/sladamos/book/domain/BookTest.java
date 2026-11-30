package com.sladamos.book.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private final Person jan = new Person("Jan");
    private final BookId id = new BookId(UUID.randomUUID());

    private Book dune() {
        return new Book(id, new Title("Dune"), Set.of(new AuthorName("Frank Herbert")));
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
        assertThatThrownBy(() -> new Book(id, new Title("Dune"), Set.of()))
                .isInstanceOf(BookRuleViolationException.class)
                .hasMessage("book.authors.required");
        assertThatThrownBy(() -> dune().changeAuthors(null)).isInstanceOf(BookRuleViolationException.class);
    }

    @Test
    void shouldRequireIdAndTitle() {
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"));

        assertThatThrownBy(() -> new Book(null, new Title("Dune"), authors)).isInstanceOf(InvalidValueException.class);
        assertThatThrownBy(() -> new Book(id, null, authors)).isInstanceOf(InvalidValueException.class);
    }

    @Test
    void shouldIgnoreDuplicateAuthorsDifferingInCaseAndSpaces() {
        Book book = dune();

        book.changeAuthors(Set.of(new AuthorName("Frank Herbert"), new AuthorName("Brian Herbert")));

        assertThat(book.authors())
                .containsExactlyInAnyOrder(new AuthorName("frank  herbert"), new AuthorName("Brian Herbert"));
    }

    @Test
    void shouldKeepReadDateWhenBookIsLent() {
        Book book = dune();
        ReadDate date = new ReadDate(LocalDate.parse("2026-01-10"), clock);
        book.finishReading(date);

        book.lendTo(jan);

        assertThat(book.reading().finishedOn()).contains(date);
        assertThat(book.copy().person()).contains(jan);
    }

    @Test
    void shouldRecordEventsForLendingAndReturning() {
        Book book = dune();

        book.lendTo(jan);
        book.returnFromBorrower();

        assertThat(book.pullEvents())
                .containsExactly(new BookEvent.BookLent(id, jan), new BookEvent.BookReturnedByBorrower(id, jan));
        assertThat(book.pullEvents()).isEmpty();
    }

    @Test
    void shouldKeepReadingAndRatingOfBorrowedBookGivenBackToOwner() {
        Book book =
                new Book(id, new Title("Dune"), Set.of(new AuthorName("Frank Herbert")), new Copy.BorrowedFrom(jan));
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-10"), clock);
        ReturnDate returnedOn = new ReturnDate(LocalDate.parse("2026-11-20"), clock);

        book.finishReading(readOn);
        book.rate(new Rating(5));
        book.giveBackToOwner(returnedOn);

        assertThat(book.copy()).isEqualTo(new Copy.ReturnedToOwner(jan, returnedOn));
        assertThat(book.reading().finishedOn()).contains(readOn);
        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.pullEvents())
                .containsExactly(
                        new BookEvent.ReadingFinished(id, readOn),
                        new BookEvent.BookGivenBackToOwner(id, jan, returnedOn));
    }

    @Test
    void shouldBorrowWishedBook() {
        Book book = new Book(id, new Title("Dune"), Set.of(new AuthorName("Frank Herbert")), new Copy.Wishlist());

        book.borrowFrom(jan);

        assertThat(book.copy()).isEqualTo(new Copy.BorrowedFrom(jan));
        assertThat(book.pullEvents()).containsExactly(new BookEvent.BookBorrowed(id, jan));
    }

    @Test
    void shouldPutWishedBookOnShelfWhenAcquired() {
        Book book = new Book(id, new Title("Dune"), Set.of(new AuthorName("Frank Herbert")), new Copy.Wishlist());

        book.acquire();

        assertThat(book.copy().status()).isEqualTo(CopyStatus.ON_SHELF);
        assertThat(book.pullEvents()).containsExactly(new BookEvent.BookAcquired(id));
    }

    @Test
    void shouldRequireInitialCopy() {
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"));

        assertThatThrownBy(() -> new Book(id, new Title("Dune"), authors, null))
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

        book.rate(new Rating(5));
        book.changeIsbn(new Isbn("9780441172719"));
        book.changePageCount(new PageCount(412));
        book.describe(new Description("Desert planet"));
        book.changePublisher(new Publisher("Rebis"));
        book.changeGenres(Set.of(new Genre("Sci-Fi")));
        book.markFavorite();

        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.isbn()).contains(new Isbn("9780441172719"));
        assertThat(book.pageCount()).contains(new PageCount(412));
        assertThat(book.description()).contains(new Description("Desert planet"));
        assertThat(book.publisher()).contains(new Publisher("Rebis"));
        assertThat(book.genres()).containsExactly(new Genre("sci-fi"));
        assertThat(book.isFavorite()).isTrue();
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
        Book same = new Book(id, new Title("Other"), Set.of(new AuthorName("Someone")));

        assertThat(dune()).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(dune()).isNotEqualTo(new Book(new BookId(UUID.randomUUID()), new Title("Dune"), dune().authors()));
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
    void shouldRequireCoverWhenChangingIt() {
        assertThatThrownBy(() -> dune().changeCover(null))
                .isInstanceOf(InvalidValueException.class)
                .hasMessage("book.validation.cover");
        assertThatThrownBy(() -> new CoverId(null)).isInstanceOf(InvalidValueException.class);
    }
}
