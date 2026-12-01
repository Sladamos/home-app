package com.sladamos.book.api;

import com.sladamos.book.api.request.AddBookRequest;
import com.sladamos.book.api.request.EditBookRequest;
import com.sladamos.book.application.catalog.AddBook;
import com.sladamos.book.application.catalog.BookCatalogService;
import com.sladamos.book.application.catalog.EditBook;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookCatalogService bookCatalogService;

    private final BookQueries bookQueries;

    private final BookRequestMapper bookRequestMapper;

    public BookController(
            BookCatalogService bookCatalogService, BookQueries bookQueries, BookRequestMapper bookRequestMapper) {
        this.bookCatalogService = bookCatalogService;
        this.bookQueries = bookQueries;
        this.bookRequestMapper = bookRequestMapper;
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

    @PostMapping
    public ResponseEntity<BookView> add(@RequestBody AddBookRequest request) {
        AddBook command = bookRequestMapper.addBook(request);
        BookId id = bookCatalogService.add(command);
        return created(id);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void edit(@PathVariable UUID id, @RequestBody EditBookRequest request) {
        BookId bookId = new BookId(id);
        EditBook command = bookRequestMapper.editBook(bookId, request);
        bookCatalogService.edit(command);
    }

    @PostMapping("/{id}/duplicate")
    public ResponseEntity<BookView> duplicate(@PathVariable UUID id) {
        BookId sourceId = new BookId(id);
        BookId duplicateId = bookCatalogService.duplicate(sourceId);
        return created(duplicateId);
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

    private ResponseEntity<BookView> created(BookId id) {
        BookView view = viewOf(id);
        URI location = URI.create("/api/books/" + id.value());
        return ResponseEntity.created(location).body(view);
    }

    private BookView viewOf(BookId id) {
        return bookQueries.book(id).orElseThrow(() -> new BookNotFoundException(id));
    }
}
