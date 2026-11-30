package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookDuplicator;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.CoverId;
import com.sladamos.book.domain.CoverStorage;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class BookCatalogService {

    private final BookRepository books;
    private final CoverStorage covers;
    private final BookDuplicator duplicator;
    private final Clock clock;

    public BookCatalogService(BookRepository books, CoverStorage covers, BookDuplicator duplicator, Clock clock) {
        this.books = books;
        this.covers = covers;
        this.duplicator = duplicator;
        this.clock = clock;
    }

    public BookId add(AddBook command) {
        Book book = new Book(books.nextId(), command.title(), command.authors(), command.copy());
        command.details().applyTo(book);
        command.readOn().ifPresent(book::finishReading);
        command.cover().map(covers::store).ifPresent(book::changeCover);
        books.save(book);
        return book.id();
    }

    public void edit(EditBook command) {
        Book book = books.get(command.id());
        book.retitle(command.title());
        book.changeAuthors(command.authors());
        command.details().applyTo(book);
        books.save(book);
    }

    public void changeCover(BookId id, byte[] image) {
        Book book = books.get(id);
        Optional<CoverId> previous = book.cover();
        book.changeCover(covers.store(image));
        books.save(book);
        previous.ifPresent(covers::remove);
    }

    public void removeCover(BookId id) {
        Book book = books.get(id);
        Optional<CoverId> previous = book.cover();
        book.removeCover();
        books.save(book);
        previous.ifPresent(covers::remove);
    }

    public BookId duplicate(BookId id) {
        Book duplicate = duplicator.duplicate(books.get(id), books.nextId(), books.titles());
        books.save(duplicate);
        return duplicate.id();
    }

    public void moveToTrash(BookId id) {
        Book book = books.get(id);
        book.moveToTrash(clock.instant());
        books.save(book);
    }

    public void restore(BookId id) {
        Book book = books.get(id);
        book.restore();
        books.save(book);
    }

    public void emptyTrash() {
        books.trashed().forEach(this::deletePermanently);
    }

    public void purgeExpiredTrash() {
        Instant now = clock.instant();
        books.trashed().stream().filter(book -> book.isDueForPurge(now)).forEach(this::deletePermanently);
    }

    private void deletePermanently(Book book) {
        books.remove(book);
        book.cover().ifPresent(covers::remove);
    }
}
