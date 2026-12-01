package com.sladamos.book.api;

import com.sladamos.book.api.request.BookCopyRequest;
import com.sladamos.book.api.request.BookReadingRequest;
import com.sladamos.book.api.request.PatchBookRequest;
import com.sladamos.book.api.request.PutBookRequest;
import com.sladamos.book.application.BookReadingService;
import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.ChangeBookReadingCommand;
import com.sladamos.book.application.catalog.BookCatalogService;
import com.sladamos.book.application.catalog.DuplicateBookCommand;
import com.sladamos.book.application.catalog.PatchBookCommand;
import com.sladamos.book.application.catalog.PutBookCommand;
import com.sladamos.book.application.catalog.PutOutcome;
import com.sladamos.book.application.copy.BookCopyService;
import com.sladamos.book.application.copy.ChangeBookCopyCommand;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Books")
public class BookController {

    private final BookCatalogService bookCatalogService;

    private final BookCopyService bookCopyService;

    private final BookReadingService bookReadingService;

    private final BookTrashService bookTrashService;

    private final BookQueries bookQueries;

    private final BookRequestMapper bookRequestMapper;

    public BookController(
            BookCatalogService bookCatalogService,
            BookCopyService bookCopyService,
            BookReadingService bookReadingService,
            BookTrashService bookTrashService,
            BookQueries bookQueries,
            BookRequestMapper bookRequestMapper) {
        this.bookCatalogService = bookCatalogService;
        this.bookCopyService = bookCopyService;
        this.bookReadingService = bookReadingService;
        this.bookTrashService = bookTrashService;
        this.bookQueries = bookQueries;
        this.bookRequestMapper = bookRequestMapper;
    }

    @GetMapping
    public List<BookSummary> bookShelf() {
        return bookQueries.shelf();
    }

    @GetMapping("/{id}")
    public BookView book(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        return viewOf(bookId);
    }

    @PutMapping("/{id}")
    @ApiResponse(responseCode = "201", description = "Book created")
    @ApiResponse(responseCode = "200", description = "Title, authors and details replaced")
    public ResponseEntity<BookView> putBook(@PathVariable UUID id, @RequestBody PutBookRequest request) {
        BookId bookId = new BookId(id);
        PutBookCommand command = bookRequestMapper.putBookCommand(bookId, request);
        PutOutcome outcome = bookCatalogService.put(command);
        return viewAfter(bookId, outcome);
    }

    @PatchMapping("/{id}")
    public BookView patchBook(@PathVariable UUID id, @RequestBody PatchBookRequest request) {
        BookId bookId = new BookId(id);
        PatchBookCommand command = bookRequestMapper.patchBookCommand(bookId, request);
        bookCatalogService.patch(command);
        return viewOf(bookId);
    }

    @PutMapping("/{id}/duplicate-of/{sourceId}")
    @ApiResponse(responseCode = "201", description = "Duplicate created")
    @ApiResponse(responseCode = "200", description = "Duplicate already existed")
    public ResponseEntity<BookView> duplicateBook(@PathVariable UUID id, @PathVariable UUID sourceId) {
        BookId duplicateId = new BookId(id);
        BookId bookSourceId = new BookId(sourceId);
        DuplicateBookCommand command = new DuplicateBookCommand(bookSourceId, duplicateId);
        PutOutcome outcome = bookCatalogService.duplicate(command);
        return viewAfter(duplicateId, outcome);
    }

    @PutMapping("/{id}/copy")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeBookCopy(@PathVariable UUID id, @RequestBody BookCopyRequest request) {
        BookId bookId = new BookId(id);
        ChangeBookCopyCommand command = bookRequestMapper.changeBookCopyCommand(bookId, request);
        bookCopyService.changeCopy(command);
    }

    @PutMapping("/{id}/reading")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeBookReading(@PathVariable UUID id, @RequestBody BookReadingRequest request) {
        BookId bookId = new BookId(id);
        ChangeBookReadingCommand command = bookRequestMapper.changeBookReadingCommand(bookId, request);
        bookReadingService.changeReading(command);
    }

    @PutMapping("/{id}/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveBookToTrash(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookTrashService.moveToTrash(bookId);
    }

    @DeleteMapping("/{id}/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restoreBookFromTrash(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookTrashService.restore(bookId);
    }

    @PutMapping(path = "/{id}/cover", consumes = "image/*")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeBookCover(@PathVariable UUID id, @RequestBody byte[] image) {
        BookId bookId = new BookId(id);
        bookCatalogService.changeCover(bookId, image);
    }

    @DeleteMapping("/{id}/cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeBookCover(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookCatalogService.removeCover(bookId);
    }

    private ResponseEntity<BookView> viewAfter(BookId id, PutOutcome outcome) {
        BookView view = viewOf(id);
        HttpStatus status = outcome == PutOutcome.CREATED ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(view);
    }

    private BookView viewOf(BookId id) {
        return bookQueries.book(id).orElseThrow(() -> new BookNotFoundException(id));
    }
}
