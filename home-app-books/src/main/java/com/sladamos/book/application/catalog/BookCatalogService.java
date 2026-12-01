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

    public PutOutcome put(PutBook command) {
        Optional<Book> existing = bookRepository.findById(command.id());
        if (existing.isPresent()) {
            EditBook replacement = new EditBook(command.id(), command.title(), command.authors(), command.details());
            edit(replacement);
            return PutOutcome.REPLACED;
        }
        create(command);
        return PutOutcome.CREATED;
    }

    private void create(PutBook command) {
        InitialBookState initialState =
                new InitialBookState(command.title(), command.authors(), command.copy(), command.reading());
        Book book = new Book(command.id(), initialState);
        book.changeDetails(command.details());
        Optional.ofNullable(command.cover()).map(coverStorage::store).ifPresent(book::changeCover);
        bookRepository.save(book);
    }

    public void edit(EditBook command) {
        Book book = bookRepository.get(command.id());
        book.retitle(command.title());
        book.changeAuthors(command.authors());
        book.changeDetails(command.details());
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

    public BookId duplicate(BookId id) {
        Book source = bookRepository.get(id);
        Book duplicate = bookDuplicationService.duplicate(source);
        bookRepository.save(duplicate);
        return duplicate.id();
    }
}
