package com.sladamos.book.api;

import com.sladamos.book.application.shelf.BookShelfService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/books/publishers", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Book publishers")
public class PublisherController {

    private final BookShelfService bookShelfService;

    public PublisherController(BookShelfService bookShelfService) {
        this.bookShelfService = bookShelfService;
    }

    @GetMapping
    public List<String> publishers() {
        return bookShelfService.publishers();
    }
}
