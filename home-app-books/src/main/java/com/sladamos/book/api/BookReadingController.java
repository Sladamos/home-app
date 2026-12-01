package com.sladamos.book.api;

import com.sladamos.book.api.request.DateRequest;
import com.sladamos.book.application.BookReadingService;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.reading.ReadDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/{id}/reading")
public class BookReadingController {

    private final BookReadingService bookReadingService;

    private final BookRequestMapper bookRequestMapper;

    public BookReadingController(BookReadingService bookReadingService, BookRequestMapper bookRequestMapper) {
        this.bookReadingService = bookReadingService;
        this.bookRequestMapper = bookRequestMapper;
    }

    @PostMapping("/start")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void start(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookReadingService.start(bookId);
    }

    @PostMapping("/finish")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void finish(@PathVariable UUID id, @RequestBody(required = false) DateRequest request) {
        BookId bookId = new BookId(id);
        ReadDate finishedOn = bookRequestMapper.readDate(request);
        bookReadingService.finish(bookId, finishedOn);
    }

    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookReadingService.reset(bookId);
    }
}
