package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.Person;
import com.sladamos.book.domain.ReturnDate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class BookLendingService {

    private final BookRepository books;

    public BookLendingService(BookRepository books) {
        this.books = books;
    }

    public void lend(BookId id, Person borrower) {
        Book book = books.get(id);
        book.lendTo(borrower);
        books.save(book);
    }

    public void takeBack(BookId id) {
        Book book = books.get(id);
        book.returnFromBorrower();
        books.save(book);
    }

    public void borrow(BookId id, Person owner) {
        Book book = books.get(id);
        book.borrowFrom(owner);
        books.save(book);
    }

    public void giveBack(BookId id, ReturnDate date) {
        Book book = books.get(id);
        book.giveBackToOwner(date);
        books.save(book);
    }

    public void acquire(BookId id) {
        Book book = books.get(id);
        book.acquire();
        books.save(book);
    }
}
