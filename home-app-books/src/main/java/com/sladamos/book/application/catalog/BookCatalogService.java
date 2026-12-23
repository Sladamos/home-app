package com.sladamos.book.application.catalog;

import com.sladamos.book.application.series.EmptySeriesCleanupService;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookCatalogService {

    private final BookRepository bookRepository;
    private final CoverStorage coverStorage;
    private final BookDuplicationService bookDuplicationService;
    private final SeriesRepository seriesRepository;
    private final EmptySeriesCleanupService emptySeriesCleanupService;

    public BookCatalogService(
            BookRepository bookRepository,
            CoverStorage coverStorage,
            BookDuplicationService bookDuplicationService,
            SeriesRepository seriesRepository,
            EmptySeriesCleanupService emptySeriesCleanupService) {
        this.bookRepository = bookRepository;
        this.coverStorage = coverStorage;
        this.bookDuplicationService = bookDuplicationService;
        this.seriesRepository = seriesRepository;
        this.emptySeriesCleanupService = emptySeriesCleanupService;
    }

    public PutOutcome put(PutBookCommand command) {
        Optional<Book> existing = bookRepository.findById(command.id());
        if (existing.isPresent()) {
            Book book = existing.get();
            replaceCatalogData(book, command);
            return PutOutcome.ALREADY_EXISTED;
        }
        create(command);
        return PutOutcome.CREATED;
    }

    public void patch(PatchBookCommand command) {
        Book book = bookRepository.get(command.id());
        Optional<SeriesId> previousSeries = emptySeriesCleanupService.seriesOf(book);
        if (command.title() != null) {
            book.retitle(command.title());
        }
        if (command.authors() != null) {
            book.changeAuthors(command.authors());
        }
        if (command.details() != null) {
            ensureSeriesExists(command.details());
            book.changeDetails(command.details());
        }
        if (command.copy() != null) {
            book.changeCopy(command.copy());
        }
        if (command.reading() != null) {
            book.changeReading(command.reading());
        }
        bookRepository.save(book);
        emptySeriesCleanupService.removeIfEmpty(previousSeries);
    }

    public void changeCover(BookId id, byte[] image) {
        Book book = bookRepository.get(id);
        Optional<CoverId> previous = book.cover();
        CoverId newCover = coverStorage.store(image);
        book.changeCover(newCover);
        bookRepository.save(book);
        previous.ifPresent(coverStorage::remove);
    }

    public void removeCover(BookId id) {
        Book book = bookRepository.get(id);
        Optional<CoverId> previous = book.cover();
        book.removeCover();
        bookRepository.save(book);
        previous.ifPresent(coverStorage::remove);
    }

    public PutOutcome duplicate(DuplicateBookCommand command) {
        Optional<Book> existing = bookRepository.findById(command.duplicateId());
        if (existing.isPresent()) {
            return PutOutcome.ALREADY_EXISTED;
        }
        Book source = bookRepository.get(command.sourceId());
        Book duplicate = bookDuplicationService.duplicate(source, command.duplicateId());
        bookRepository.save(duplicate);
        return PutOutcome.CREATED;
    }

    private void create(PutBookCommand command) {
        InitialBookState initialState =
                new InitialBookState(command.title(), command.authors(), command.copy(), command.reading());
        Book book = new Book(command.id(), initialState);
        ensureSeriesExists(command.details());
        book.changeDetails(command.details());
        Optional.ofNullable(command.cover()).map(coverStorage::store).ifPresent(book::changeCover);
        bookRepository.save(book);
    }

    private void replaceCatalogData(Book book, PutBookCommand command) {
        Optional<SeriesId> previousSeries = emptySeriesCleanupService.seriesOf(book);
        book.retitle(command.title());
        book.changeAuthors(command.authors());
        ensureSeriesExists(command.details());
        book.changeDetails(command.details());
        bookRepository.save(book);
        emptySeriesCleanupService.removeIfEmpty(previousSeries);
    }

    private void ensureSeriesExists(BookDetails details) {
        Optional<SeriesId> series = Optional.ofNullable(details.series()).map(SeriesPlacement::series);
        boolean unknown = series.flatMap(seriesRepository::findById).isEmpty();
        if (series.isPresent() && unknown) {
            throw new BookRuleViolationException("book.series.unknown");
        }
    }
}
