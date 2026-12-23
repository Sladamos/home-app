package com.sladamos.book.application;

import com.sladamos.book.application.series.EmptySeriesCleanupService;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.series.SeriesId;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookTrashService {

    private final BookRepository bookRepository;
    private final CoverStorage coverStorage;
    private final Clock clock;
    private final EmptySeriesCleanupService emptySeriesCleanupService;

    public BookTrashService(
            BookRepository bookRepository,
            CoverStorage coverStorage,
            Clock clock,
            EmptySeriesCleanupService emptySeriesCleanupService) {
        this.bookRepository = bookRepository;
        this.coverStorage = coverStorage;
        this.clock = clock;
        this.emptySeriesCleanupService = emptySeriesCleanupService;
    }

    public void moveToTrash(BookId id) {
        Book book = bookRepository.get(id);
        if (book.isInTrash()) {
            return;
        }
        Instant now = clock.instant();
        book.moveToTrash(now);
        bookRepository.save(book);
    }

    public void restore(BookId id) {
        Book book = bookRepository.get(id);
        if (!book.isInTrash()) {
            return;
        }
        book.restore();
        bookRepository.save(book);
    }

    public void emptyTrash() {
        List<Book> trashed = bookRepository.trashed();
        trashed.forEach(this::deletePermanently);
    }

    public void purgeExpiredTrash() {
        Instant now = clock.instant();
        List<Book> trashed = bookRepository.trashed();
        trashed.stream().filter(book -> book.isDueForPurge(now)).forEach(this::deletePermanently);
    }

    private void deletePermanently(Book book) {
        Optional<SeriesId> series = emptySeriesCleanupService.seriesOf(book);
        bookRepository.remove(book);
        book.cover().ifPresent(coverStorage::remove);
        emptySeriesCleanupService.removeIfEmpty(series);
    }
}
