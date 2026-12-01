package com.sladamos.book.api;

import com.sladamos.book.application.BookTrashService;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.TrashedBook;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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

    @DeleteMapping("/api/trash")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void emptyTrash() {
        bookTrashService.emptyTrash();
    }
}
