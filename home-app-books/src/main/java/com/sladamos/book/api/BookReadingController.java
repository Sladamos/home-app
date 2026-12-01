package com.sladamos.book.api;

import com.sladamos.book.api.request.BookReadingRequest;
import com.sladamos.book.application.BookReadingService;
import com.sladamos.book.application.ChangeBookReadingCommand;
import com.sladamos.book.domain.BookId;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookReadingController {

    private final BookReadingService bookReadingService;

    private final BookRequestMapper bookRequestMapper;

    public BookReadingController(BookReadingService bookReadingService, BookRequestMapper bookRequestMapper) {
        this.bookReadingService = bookReadingService;
        this.bookRequestMapper = bookRequestMapper;
    }

    @PutMapping("/api/books/{id}/reading")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeReading(@PathVariable UUID id, @RequestBody BookReadingRequest request) {
        BookId bookId = new BookId(id);
        ChangeBookReadingCommand command = bookRequestMapper.changeBookReadingCommand(bookId, request);
        bookReadingService.changeReading(command);
    }
}
