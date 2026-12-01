package com.sladamos.book.api;

import com.sladamos.book.api.request.DateRequest;
import com.sladamos.book.api.request.PersonOnDateRequest;
import com.sladamos.book.application.lending.BookLendingService;
import com.sladamos.book.application.lending.BorrowBook;
import com.sladamos.book.application.lending.LendBook;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/books/{id}")
public class BookCopyController {

    private final BookLendingService bookLendingService;

    private final BookRequestMapper bookRequestMapper;

    public BookCopyController(BookLendingService bookLendingService, BookRequestMapper bookRequestMapper) {
        this.bookLendingService = bookLendingService;
        this.bookRequestMapper = bookRequestMapper;
    }

    @PostMapping("/lend")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void lend(@PathVariable UUID id, @RequestBody PersonOnDateRequest request) {
        BookId bookId = new BookId(id);
        LendBook command = bookRequestMapper.lendBook(bookId, request);
        bookLendingService.lend(command);
    }

    @PostMapping("/take-back")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void takeBack(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookLendingService.takeBack(bookId);
    }

    @PostMapping("/borrow")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrow(@PathVariable UUID id, @RequestBody PersonOnDateRequest request) {
        BookId bookId = new BookId(id);
        BorrowBook command = bookRequestMapper.borrowBook(bookId, request);
        bookLendingService.borrow(command);
    }

    @PostMapping("/give-back")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void giveBack(@PathVariable UUID id, @RequestBody DateRequest request) {
        BookId bookId = new BookId(id);
        CopyDate givenBackOn = bookRequestMapper.copyDate(request);
        bookLendingService.giveBack(bookId, givenBackOn);
    }

    @PostMapping("/acquire")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acquire(@PathVariable UUID id) {
        BookId bookId = new BookId(id);
        bookLendingService.acquire(bookId);
    }
}
