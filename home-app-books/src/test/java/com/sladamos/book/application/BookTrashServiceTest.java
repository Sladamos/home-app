package com.sladamos.book.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sladamos.book.application.series.EmptySeriesCleanupService;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.InMemoryCoverStorage;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.InMemorySeriesRepository;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookTrashServiceTest {

    private final InMemoryBookRepository bookRepository = new InMemoryBookRepository();
    private final InMemoryCoverStorage coverStorage = new InMemoryCoverStorage();
    private final InMemorySeriesRepository seriesRepository = new InMemorySeriesRepository();
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T12:00:00Z"), ZoneOffset.UTC);
    private final BookTrashService bookTrashService = bookTrashServiceAt(clock);

    private BookTrashService bookTrashServiceAt(Clock time) {
        return new BookTrashService(
                bookRepository, coverStorage, time, new EmptySeriesCleanupService(seriesRepository, bookRepository));
    }

    private BookId storedDune() {
        BookId id = bookRepository.nextId();
        Set<AuthorName> authors = Set.of(new AuthorName("Frank Herbert"));
        Book book = new Book(id, new InitialBookState(new Title("Diuna"), new Authors(authors)));
        bookRepository.save(book);
        return id;
    }

    @Test
    void shouldMoveBookToTrashAndRestoreIt() {
        BookId id = storedDune();

        bookTrashService.moveToTrash(id);
        Book trashed = bookRepository.get(id);
        assertThat(trashed.trashedAt()).contains(clock.instant());
        assertThat(trashed.purgeDueAt()).contains(Instant.parse("2026-12-07T12:00:00Z"));

        bookTrashService.moveToTrash(id);
        bookTrashService.restore(id);
        bookTrashService.restore(id);
        Book restored = bookRepository.get(id);
        assertThat(restored.isInTrash()).isFalse();
    }

    @Test
    void shouldEmptyTrashWithCoversAndKeepOtherBooks() {
        BookId withCover = storedDune();
        CoverId cover = coverStorage.store(new byte[] {1});
        Book bookWithCover = bookRepository.get(withCover);
        bookWithCover.changeCover(cover);
        BookId withoutCover = storedDune();
        BookId kept = storedDune();
        bookTrashService.moveToTrash(withCover);
        bookTrashService.moveToTrash(withoutCover);

        bookTrashService.emptyTrash();

        assertThat(bookRepository.size()).isOne();
        assertThat(bookRepository.findById(kept)).isPresent();
        assertThat(coverStorage.size()).isZero();
    }

    @Test
    void shouldRemoveTheSeriesOnlyWhenItsLastBookLeavesTheTrashForGood() {
        Series dune = new Series(new SeriesId(UUID.randomUUID()), new SeriesName("Kroniki Diuny"), Set.of());
        seriesRepository.save(dune);
        BookId id = storedDune();
        Book book = bookRepository.get(id);
        book.placeInSeries(new SeriesPlacement(dune.id(), new SeriesPosition(SeriesSlot.PART, 1)));
        bookTrashService.moveToTrash(id);

        assertThat(seriesRepository.findById(dune.id())).isPresent();

        bookTrashService.emptyTrash();

        assertThat(seriesRepository.findById(dune.id())).isEmpty();
    }

    @Test
    void shouldPurgeOnlyBooksTrashedAtLeastSevenDaysAgo() {
        BookId old = storedDune();
        bookTrashService.moveToTrash(old);
        BookId recent = storedDune();
        Clock threeDaysLater = Clock.offset(clock, Duration.ofDays(3));
        bookTrashServiceAt(threeDaysLater).moveToTrash(recent);

        Clock sevenDaysLater = Clock.offset(clock, Duration.ofDays(7));
        bookTrashServiceAt(sevenDaysLater).purgeExpiredTrash();

        assertThat(bookRepository.findById(old)).isEmpty();
        assertThat(bookRepository.findById(recent)).isPresent();
    }

    @Test
    void shouldReportMissingBook() {
        BookId missing = new BookId(UUID.randomUUID());

        assertThatThrownBy(() -> bookTrashService.moveToTrash(missing))
                .isInstanceOfSatisfying(BookNotFoundException.class, exception -> {
                    assertThat(exception.id()).isEqualTo(missing);
                    assertThat(exception.messageKey()).isEqualTo("book.notFound");
                });
    }
}
