package com.sladamos.book.legacy;

import com.sladamos.book.legacy.dto.GetBookResponse;
import com.sladamos.book.legacy.dto.GetBooksResponse;
import com.sladamos.book.legacy.dto.PatchBookRequest;
import com.sladamos.book.legacy.dto.PutBookRequest;
import com.sladamos.book.legacy.functions.BookToResponseFunction;
import com.sladamos.book.legacy.functions.BooksToResponseFunction;
import com.sladamos.book.legacy.functions.RequestToBookFunction;
import com.sladamos.book.legacy.functions.RequestToUpdateBookFunction;
import com.sladamos.book.legacy.model.BookEntity;
import com.sladamos.common.exception.DuplicationException;
import com.sladamos.common.exception.NotFoundException;
import com.sladamos.common.exception.RuntimeValidationException;
import com.sladamos.common.exception.ValidationException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private static final Logger log = LoggerFactory.getLogger(BookController.class);

    private final BookService service;

    private final BooksToResponseFunction booksToResponse;

    private final BookToResponseFunction bookToResponse;

    private final RequestToBookFunction requestToBook;

    private final RequestToUpdateBookFunction requestToUpdateBook;

    public BookController(
            BookService service,
            BooksToResponseFunction booksToResponse,
            BookToResponseFunction bookToResponse,
            RequestToBookFunction requestToBook,
            RequestToUpdateBookFunction requestToUpdateBook) {
        this.service = service;
        this.booksToResponse = booksToResponse;
        this.bookToResponse = bookToResponse;
        this.requestToBook = requestToBook;
        this.requestToUpdateBook = requestToUpdateBook;
    }

    @GetMapping
    public GetBooksResponse getBooks() {
        log.info("Request fetching all books");
        GetBooksResponse response = booksToResponse.apply(service.getAllBooks());
        log.info("Fetched all books: [count: {}]", response.books().size());
        return response;
    }

    @PutMapping("/{id}")
    public void putBook(@PathVariable("id") UUID id, @RequestBody PutBookRequest request) {
        log.info("Request creating book: [id: {}, title: {}]", id, request.title());
        try {
            service.createBook(requestToBook.apply(id, request));
            log.info("Book created: [id: {}, title: {}]", id, request.title());
        } catch (ValidationException | RuntimeValidationException e) {
            onValidationExceptionOccurred(id, request.title(), e);
        }
    }

    @PatchMapping("/{id}")
    public void patchBook(@PathVariable("id") UUID id, @RequestBody PatchBookRequest request) {
        log.info("Request updating book: [id: {}, title: {}]", id, request.title());
        try {
            BookEntity book = service.getBookById(id);
            log.info("Book found for update: [id: {}, title: {}]", book.getId(), book.getTitle());
            service.updateBook(requestToUpdateBook.apply(book, request));
            log.info("Book updated: [id: {}, title: {}]", book.getId(), request.title());
        } catch (NotFoundException e) {
            throw responseStatusException(id);
        } catch (ValidationException | RuntimeValidationException e) {
            onValidationExceptionOccurred(id, request.title(), e);
        }
    }

    @DeleteMapping("/{id}")
    public void deleteBook(@PathVariable("id") UUID id) {
        log.info("Request deleting book: [id: {}]", id);
        try {
            service.deleteBook(id);
            log.info("Book deleted: [id: {}]", id);
        } catch (NotFoundException e) {
            throw responseStatusException(id);
        }
    }

    @PostMapping("/{id}/duplicate")
    public GetBookResponse duplicateBook(@PathVariable("id") UUID id) {
        log.info("Request duplicating book: [id: {}]", id);
        try {
            BookEntity book = service.duplicateBook(id);
            log.info("Book duplicated: [id: {}]", id);
            return bookToResponse.apply(book);
        } catch (NotFoundException e) {
            throw responseStatusException(id);
        } catch (ValidationException | RuntimeValidationException | DuplicationException e) {
            log.info("Book duplication failed: [id: {}, reason: {}]", id, e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
    }

    private ResponseStatusException responseStatusException(UUID id) throws ResponseStatusException {
        log.info("Book not found: [id: {}]", id);
        return new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    private void onValidationExceptionOccurred(UUID id, String title, Throwable e) {
        log.info("Book validation failed: [id: {}, title: {}, reason: {}]", id, title, e.getMessage());
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }
}
