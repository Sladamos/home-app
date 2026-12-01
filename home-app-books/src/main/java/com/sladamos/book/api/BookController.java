package com.sladamos.book.api;

import com.sladamos.book.api.request.PatchableBookFields;
import com.sladamos.book.api.request.PutBookRequest;
import com.sladamos.book.application.catalog.BookCatalogService;
import com.sladamos.book.application.catalog.DuplicateBookCommand;
import com.sladamos.book.application.catalog.EditBookCommand;
import com.sladamos.book.application.catalog.PutBookCommand;
import com.sladamos.book.application.catalog.PutOutcome;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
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
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private static final String MERGE_PATCH_JSON = "application/merge-patch+json";

    private final BookCatalogService bookCatalogService;

    private final BookQueries bookQueries;

    private final BookRequestMapper bookRequestMapper;

    private final BookMergePatch bookMergePatch;

    public BookController(
            BookCatalogService bookCatalogService,
            BookQueries bookQueries,
            BookRequestMapper bookRequestMapper,
            BookMergePatch bookMergePatch) {
        this.bookCatalogService = bookCatalogService;
        this.bookQueries = bookQueries;
        this.bookRequestMapper = bookRequestMapper;
        this.bookMergePatch = bookMergePatch;
    }

    @GetMapping
    public List<BookSummary> shelf() {
        return bookQueries.shelf();
    }

    @GetMapping("/{id}")
    public BookView book(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        return viewOf(bookId);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BookView> put(@PathVariable UUID id, @RequestBody PutBookRequest request) {
        BookId bookId = new BookId(id);
        PutBookCommand command = bookRequestMapper.putBookCommand(bookId, request);
        PutOutcome outcome = bookCatalogService.put(command);
        return viewAfter(bookId, outcome);
    }

    @PatchMapping(
            path = "/{id}",
            consumes = {MERGE_PATCH_JSON, MediaType.APPLICATION_JSON_VALUE})
    public BookView patch(@PathVariable UUID id, @RequestBody JsonNode patch) {
        BookId bookId = new BookId(id);
        BookView current = viewOf(bookId);
        PatchableBookFields patched = bookMergePatch.apply(current, patch);
        EditBookCommand command = bookRequestMapper.editBookCommand(bookId, patched);
        bookCatalogService.edit(command);
        return viewOf(bookId);
    }

    @PutMapping("/{id}/duplicate-of/{sourceId}")
    public ResponseEntity<BookView> duplicate(@PathVariable UUID id, @PathVariable UUID sourceId) {
        BookId duplicateId = new BookId(id);
        BookId bookSourceId = new BookId(sourceId);
        DuplicateBookCommand command = new DuplicateBookCommand(bookSourceId, duplicateId);
        PutOutcome outcome = bookCatalogService.duplicate(command);
        return viewAfter(duplicateId, outcome);
    }

    @PutMapping(path = "/{id}/cover", consumes = "image/*")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeCover(@PathVariable UUID id, @RequestBody byte[] image) {
        BookId bookId = new BookId(id);
        bookCatalogService.changeCover(bookId, image);
    }

    @DeleteMapping("/{id}/cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeCover(@PathVariable UUID id) {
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
