package com.sladamos.book.api;

import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.TrashedBook;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/trash", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book trash")
public class BookTrashController {

    private final BookTrashService bookTrashService;

    private final BookQueries bookQueries;

    public BookTrashController(BookTrashService bookTrashService, BookQueries bookQueries) {
        this.bookTrashService = bookTrashService;
        this.bookQueries = bookQueries;
    }

    @GetMapping
    public List<TrashedBook> bookTrash() {
        return bookQueries.trash();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void emptyBookTrash() {
        bookTrashService.emptyTrash();
    }
}
