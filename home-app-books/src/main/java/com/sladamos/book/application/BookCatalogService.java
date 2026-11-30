package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookCatalogService {

    private final BookRepository bookRepository;
    private final CoverStorage coverStorage;
    private final BookDuplicationService bookDuplicationService;
    private final Clock clock;

    public BookCatalogService(
            BookRepository bookRepository,
            CoverStorage coverStorage,
            BookDuplicationService bookDuplicationService,
            Clock clock) {
        this.bookRepository = bookRepository;
        this.coverStorage = coverStorage;
        this.bookDuplicationService = bookDuplicationService;
        this.clock = clock;
    }

    public BookId add(AddBook command) {
        Book book = new Book(
                bookRepository.nextId(), command.title(), command.authors(), command.copy(), command.reading());
        command.details().applyTo(book);
        Optional.ofNullable(command.cover()).map(coverStorage::store).ifPresent(book::changeCover);
        bookRepository.save(book);
        return book.id();
    }

    public void edit(EditBook command) {
        Book book = bookRepository.get(command.id());
        book.retitle(command.title());
        book.changeAuthors(command.authors());
        command.details().applyTo(book);
        bookRepository.save(book);
    }

    public void changeCover(BookId id, byte[] image) {
        Book book = bookRepository.get(id);
        Optional<CoverId> previous = book.cover();
        book.changeCover(coverStorage.store(image));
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

    public BookId duplicate(BookId id) {
        Book duplicate = bookDuplicationService.duplicate(
                bookRepository.get(id), bookRepository.nextId(), bookRepository.titles());
        bookRepository.save(duplicate);
        return duplicate.id();
    }

    public void moveToTrash(BookId id) {
        Book book = bookRepository.get(id);
        book.moveToTrash(clock.instant());
        bookRepository.save(book);
    }

    public void restore(BookId id) {
        Book book = bookRepository.get(id);
        book.restore();
        bookRepository.save(book);
    }

    public void emptyTrash() {
        bookRepository.trashed().forEach(this::deletePermanently);
    }

    public void purgeExpiredTrash() {
        Instant now = clock.instant();
        bookRepository.trashed().stream()
                .filter(book -> book.isDueForPurge(now))
                .forEach(this::deletePermanently);
    }

    private void deletePermanently(Book book) {
        bookRepository.remove(book);
        book.cover().ifPresent(coverStorage::remove);
    }
}
