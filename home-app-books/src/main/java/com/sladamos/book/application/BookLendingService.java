package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.copy.ReturnDate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class BookLendingService {

    private final BookRepository bookRepository;

    public BookLendingService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public void lend(BookId id, Person borrower) {
        Book book = bookRepository.get(id);
        book.lendTo(borrower);
        bookRepository.save(book);
    }

    public void takeBack(BookId id) {
        Book book = bookRepository.get(id);
        book.returnFromBorrower();
        bookRepository.save(book);
    }

    public void borrow(BookId id, Person owner) {
        Book book = bookRepository.get(id);
        book.borrowFrom(owner);
        bookRepository.save(book);
    }

    public void giveBack(BookId id, ReturnDate date) {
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
