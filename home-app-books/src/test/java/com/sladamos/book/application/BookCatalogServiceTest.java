package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.copy.Copy;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.Reading;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookCatalogServiceTest {

    private final CopyDate november25 = new CopyDate(
            LocalDate.parse("2026-11-25"), Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC));

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private final BookCatalogService bookCatalogService = bookCatalogServiceAt(clock);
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

    private BookCatalogService bookCatalogServiceAt(Clock time) {
        return new BookCatalogService(
                bookRepository, coverStorage, new BookDuplicationService(bookRepository, coverStorage), time);
    }

    private BookId addDune() {
        return bookCatalogService.add(
                new AddBook(new Title("Diuna"), herbert, noDetails, new Copy.OnShelf(), new Reading.NotRead(), null));
    }

    private Book stored(BookId id) {
        return bookRepository.findById(id).orElseThrow();
    }

    @Test
    void shouldAddBookWithDetailsReadDateAndCover() {
        ReadDate readOn = new ReadDate(LocalDate.parse("2026-11-10"), clock);

        BookId id = bookCatalogService.add(new AddBook(
                new Title("Diuna"),
                herbert,
                details,
                new Copy.BorrowedFrom(new Person("Jan"), november25),
                new Reading.Finished(readOn),
                new byte[] {1, 2}));

        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna"));
        assertThat(book.authors()).isEqualTo(herbert);
        assertThat(book.isbn()).contains(new Isbn("9780441172719"));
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
        assertThat(book.isbn()).isEmpty();
        assertThat(book.isFavorite()).isFalse();
    }

    @Test
    void shouldEditTitleAuthorsAndDetails() {
        BookId id = addDune();
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"), new AuthorName("Brian Herbert"));

        bookCatalogService.edit(new EditBook(id, new Title("Diuna Mesjasz"), authors, details));
        bookCatalogService.edit(new EditBook(id, new Title("Diuna Mesjasz"), authors, noDetails));

        Book book = stored(id);
        assertThat(book.title()).isEqualTo(new Title("Diuna Mesjasz"));
        assertThat(book.authors()).isEqualTo(authors);
        assertThat(book.isFavorite()).isFalse();
        assertThat(book.rating()).isEmpty();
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

        BookId firstCopy = bookCatalogService.duplicate(id);
        BookId secondCopy = bookCatalogService.duplicate(firstCopy);

        assertThat(stored(firstCopy).title()).isEqualTo(new Title("Diuna (1)"));
        assertThat(stored(secondCopy).title()).isEqualTo(new Title("Diuna (2)"));
        assertThat(coverStorage.size()).isEqualTo(3);
    }

    @Test
    void shouldMoveBookToTrashAndRestoreIt() {
        BookId id = addDune();

        bookCatalogService.moveToTrash(id);
        assertThat(stored(id).trashedAt()).contains(clock.instant());
        assertThat(stored(id).purgeDueAt()).contains(Instant.parse("2026-12-07T12:00:00Z"));

        bookCatalogService.restore(id);
        assertThat(stored(id).isInTrash()).isFalse();
    }

    @Test
    void shouldEmptyTrashWithCoversAndKeepOtherBooks() {
        BookId withCover = addDune();
        bookCatalogService.changeCover(withCover, new byte[] {1});
        BookId withoutCover = addDune();
        BookId kept = addDune();
        bookCatalogService.moveToTrash(withCover);
        bookCatalogService.moveToTrash(withoutCover);

        bookCatalogService.emptyTrash();

        assertThat(bookRepository.size()).isOne();
        assertThat(bookRepository.findById(kept)).isPresent();
        assertThat(coverStorage.size()).isZero();
    }

    @Test
    void shouldPurgeOnlyBooksTrashedAtLeastSevenDaysAgo() {
        BookId old = addDune();
        bookCatalogService.moveToTrash(old);
        BookId recent = addDune();
        bookCatalogServiceAt(Clock.offset(clock, Duration.ofDays(3))).moveToTrash(recent);

        bookCatalogServiceAt(Clock.offset(clock, Duration.ofDays(7))).purgeExpiredTrash();

        assertThat(bookRepository.findById(old)).isEmpty();
        assertThat(bookRepository.findById(recent)).isPresent();
    }

    @Test
    void shouldReportMissingBook() {
        BookId missing = new BookId(UUID.randomUUID());

        assertThatThrownBy(() -> bookCatalogService.moveToTrash(missing))
                .isInstanceOfSatisfying(BookNotFoundException.class, exception -> {
                    assertThat(exception.id()).isEqualTo(missing);
                    assertThat(exception.messageKey()).isEqualTo("book.notFound");
                });
    }
}
