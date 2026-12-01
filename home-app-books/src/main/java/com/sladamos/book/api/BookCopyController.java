package com.sladamos.book.api;

import com.sladamos.book.api.request.BookCopyRequest;
import com.sladamos.book.application.copy.BookCopyService;
import com.sladamos.book.application.copy.ChangeBookCopyCommand;
import com.sladamos.book.domain.BookId;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookCopyController {

    private final BookCopyService bookCopyService;

    private final BookRequestMapper bookRequestMapper;

    public BookCopyController(BookCopyService bookCopyService, BookRequestMapper bookRequestMapper) {
        this.bookCopyService = bookCopyService;
        this.bookRequestMapper = bookRequestMapper;
    }

    @PutMapping("/api/books/{id}/copy")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeCopy(@PathVariable UUID id, @RequestBody BookCopyRequest request) {
        BookId bookId = new BookId(id);
        ChangeBookCopyCommand command = bookRequestMapper.changeBookCopyCommand(bookId, request);
        bookCopyService.changeCopy(command);
    }
}
