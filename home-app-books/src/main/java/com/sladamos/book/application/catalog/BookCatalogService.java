package com.sladamos.book.application.catalog;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.duplication.BookDuplicationService;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookCatalogService {

    private final BookRepository bookRepository;
    private final CoverStorage coverStorage;
    private final BookDuplicationService bookDuplicationService;

    public BookCatalogService(
            BookRepository bookRepository, CoverStorage coverStorage, BookDuplicationService bookDuplicationService) {
        this.bookRepository = bookRepository;
        this.coverStorage = coverStorage;
        this.bookDuplicationService = bookDuplicationService;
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
        if (command.title() != null) {
            book.retitle(command.title());
        }
        if (command.authors() != null) {
            book.changeAuthors(command.authors());
        }
        if (command.details() != null) {
            book.changeDetails(command.details());
        }
        if (command.copy() != null) {
            book.changeCopy(command.copy());
        }
        if (command.reading() != null) {
            book.changeReading(command.reading());
        }
        bookRepository.save(book);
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
        book.changeDetails(command.details());
        Optional.ofNullable(command.cover()).map(coverStorage::store).ifPresent(book::changeCover);
        bookRepository.save(book);
    }

    private void replaceCatalogData(Book book, PutBookCommand command) {
        book.retitle(command.title());
        book.changeAuthors(command.authors());
        book.changeDetails(command.details());
        bookRepository.save(book);
    }
}
