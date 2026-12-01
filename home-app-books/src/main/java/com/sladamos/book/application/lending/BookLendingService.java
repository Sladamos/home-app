package com.sladamos.book.application.lending;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.copy.CopyDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookLendingService {

    private final BookRepository bookRepository;

    public BookLendingService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public void lend(LendBook command) {
        Book book = bookRepository.get(command.bookId());
        book.lendTo(command.borrower(), command.lentOn());
        bookRepository.save(book);
    }

    public void takeBack(BookId id) {
        Book book = bookRepository.get(id);
        book.returnFromBorrower();
        bookRepository.save(book);
    }

    public void borrow(BorrowBook command) {
        Book book = bookRepository.get(command.bookId());
        book.borrowFrom(command.owner(), command.borrowedOn());
        bookRepository.save(book);
    }

    public void giveBack(BookId id, CopyDate date) {
        Book book = bookRepository.get(id);
        book.giveBackToOwner(date);
        bookRepository.save(book);
    }

    public void acquire(BookId id) {
        Book book = bookRepository.get(id);
        book.acquire();
        bookRepository.save(book);
    }
}
