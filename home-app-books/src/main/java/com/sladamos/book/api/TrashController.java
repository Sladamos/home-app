package com.sladamos.book.api;

import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.BookId;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TrashController {

    private final BookTrashService bookTrashService;

    private final BookQueries bookQueries;

    public TrashController(BookTrashService bookTrashService, BookQueries bookQueries) {
        this.bookTrashService = bookTrashService;
        this.bookQueries = bookQueries;
    }

    @GetMapping("/api/trash")
    public List<TrashedBook> trash() {
        return bookQueries.trash();
    }

    @PostMapping("/api/books/{id}/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveToTrash(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookTrashService.moveToTrash(bookId);
    }

    @PostMapping("/api/books/{id}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restore(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookTrashService.restore(bookId);
    }

    @DeleteMapping("/api/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void emptyTrash() {
        bookTrashService.emptyTrash();
    }
}
