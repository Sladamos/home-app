package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.AuthorName;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookDuplicator;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.Copy;
import com.sladamos.book.domain.CopyStatus;
import com.sladamos.book.domain.CoverId;
import com.sladamos.book.domain.CoverVariant;
import com.sladamos.book.domain.Description;
import com.sladamos.book.domain.Genre;
import com.sladamos.book.domain.InMemoryCoverStorage;
import com.sladamos.book.domain.Isbn;
import com.sladamos.book.domain.PageCount;
import com.sladamos.book.domain.Person;
import com.sladamos.book.domain.Publisher;
import com.sladamos.book.domain.Rating;
import com.sladamos.book.domain.ReadDate;
import com.sladamos.book.domain.ReadingStatus;
import com.sladamos.book.domain.Title;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookCatalogServiceTest {

    private final InMemoryBookRepository books = new InMemoryBookRepository();
    private final InMemoryCoverStorage covers = new InMemoryCoverStorage();
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private final BookCatalogService catalog = catalogAt(clock);
    private final Set<AuthorName> herbert = Set.of(new AuthorName("Frank Herbert"));
    private final BookDetails details = new BookDetails(
            Set.of(new Genre("Science Fiction")),
            new Isbn("9780441172719"),
            new Description("Pustynna planeta"),
            new Publisher("Rebis"),
            new PageCount(600),
            new Rating(5),
            true);
    private final BookDetails noDetails = new BookDetails(Set.of(), null, null, null, null, null, false);

    private BookCatalogService catalogAt(Clock time) {
        return new BookCatalogService(books, covers, new BookDuplicator(covers), time);
    }

    private BookId addDune() {
        return catalog.add(new AddBook(
                new Title("Diuna"), herbert, noDetails, new Copy.OnShelf(), Optional.empty(), Optional.empty()));
    }

    private Book stored(BookId id) {
        return books.findById(id).orElseThrow();
    }

    @Test
    void shouldAddBookWithDetailsReadDateAndCover() {
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-10"), clock);

        BookId id = catalog.add(new AddBook(
                new Title("Diuna"),
                herbert,
                details,
                new Copy.BorrowedFrom(new Person("Jan")),
                Optional.of(readOn),
                Optional.of(new byte[] {1, 2})));

        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna"));
        assertThat(book.authors()).isEqualTo(herbert);
        assertThat(book.isbn()).contains(new Isbn("9780441172719"));
        assertThat(book.rating()).contains(new Rating(5));
        assertThat(book.isFavorite()).isTrue();
        assertThat(book.copy().status()).isEqualTo(CopyStatus.BORROWED_FROM);
        assertThat(book.reading().finishedOn()).contains(readOn);
        assertThat(covers.load(book.cover().orElseThrow(), CoverVariant.FULL))
                .hasValueSatisfying(image -> assertThat(image).containsExactly(1, 2));
    }

    @Test
    void shouldAddBookWithoutOptionalData() {
        Book book = stored(addDune());

        assertThat(book.reading().status()).isEqualTo(ReadingStatus.NOT_READ);
        assertThat(book.cover()).isEmpty();
        assertThat(book.isbn()).isEmpty();
        assertThat(book.isFavorite()).isFalse();
    }

    @Test
    void shouldEditTitleAuthorsAndDetails() {
        BookId id = addDune();
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"), new AuthorName("Brian Herbert"));

        catalog.edit(new EditBook(id, new Title("Diuna Mesjasz"), authors, details));
        catalog.edit(new EditBook(id, new Title("Diuna Mesjasz"), authors, noDetails));

        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna Mesjasz"));
        assertThat(book.authors()).isEqualTo(authors);
        assertThat(book.isFavorite()).isFalse();
        assertThat(book.rating()).isEmpty();
    }

    @Test
    void shouldReplaceCoverAndDeleteOldFile() {
        BookId id = addDune();

        catalog.changeCover(id, new byte[] {1});
        CoverId first = stored(id).cover().orElseThrow();
        catalog.changeCover(id, new byte[] {2});

        CoverId second = stored(id).cover().orElseThrow();
        assertThat(second).isNotEqualTo(first);
        assertThat(covers.load(first, CoverVariant.FULL)).isEmpty();
        assertThat(covers.size()).isOne();
    }

    @Test
    void shouldRemoveCoverWithFile() {
        BookId id = addDune();
        catalog.changeCover(id, new byte[] {1});

        catalog.removeCover(id);
        catalog.removeCover(id);

        assertThat(stored(id).cover()).isEmpty();
        assertThat(covers.size()).isZero();
    }

    @Test
    void shouldDuplicateBookWithNumberedTitleAndOwnCover() {
        BookId id = addDune();
        catalog.changeCover(id, new byte[] {1});

        BookId firstCopy = catalog.duplicate(id);
        BookId secondCopy = catalog.duplicate(firstCopy);

        assertThat(stored(firstCopy).title()).isEqualTo(new Title("Diuna (1)"));
        assertThat(stored(secondCopy).title()).isEqualTo(new Title("Diuna (2)"));
        assertThat(covers.size()).isEqualTo(3);
    }

    @Test
    void shouldMoveBookToTrashAndRestoreIt() {
        BookId id = addDune();

        catalog.moveToTrash(id);
        assertThat(stored(id).trashedAt()).contains(clock.instant());
        assertThat(stored(id).purgeDueAt()).contains(Instant.parse("2026-12-07T12:00:00Z"));

        catalog.restore(id);
        assertThat(stored(id).isInTrash()).isFalse();
    }

    @Test
    void shouldEmptyTrashWithCoversAndKeepOtherBooks() {
        BookId withCover = addDune();
        catalog.changeCover(withCover, new byte[] {1});
        BookId withoutCover = addDune();
        BookId kept = addDune();
        catalog.moveToTrash(withCover);
        catalog.moveToTrash(withoutCover);

        catalog.emptyTrash();

        assertThat(books.size()).isOne();
        assertThat(books.findById(kept)).isPresent();
        assertThat(covers.size()).isZero();
    }

    @Test
    void shouldPurgeOnlyBooksTrashedAtLeastSevenDaysAgo() {
        BookId old = addDune();
        catalog.moveToTrash(old);
        BookId recent = addDune();
        catalogAt(Clock.offset(clock, Duration.ofDays(3))).moveToTrash(recent);

        catalogAt(Clock.offset(clock, Duration.ofDays(7))).purgeExpiredTrash();

        assertThat(books.findById(old)).isEmpty();
        assertThat(books.findById(recent)).isPresent();
    }

    @Test
    void shouldReportMissingBook() {
        BookId missing = new BookId(UUID.randomUUID());

        assertThatThrownBy(() -> catalog.moveToTrash(missing))
                .isInstanceOfSatisfying(BookNotFoundException.class, exception -> {
                    assertThat(exception.id()).isEqualTo(missing);
                    assertThat(exception.messageKey()).isEqualTo("book.notFound");
                });
    }
}
