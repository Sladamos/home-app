package com.sladamos.book.api;

import com.sladamos.book.application.shelf.BookShelfService;
import com.sladamos.book.application.shelf.ShelfFilterOptions;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/filter-options", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book filter options")
public class ShelfFilterOptionsController {

    private final BookShelfService bookShelfService;

    public ShelfFilterOptionsController(BookShelfService bookShelfService) {
        this.bookShelfService = bookShelfService;
    }

    @GetMapping
    public ShelfFilterOptions filterOptions() {
        return bookShelfService.filterOptions();
    }
}
