package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.Person;
import com.sladamos.book.domain.ReturnDate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class BookLending {

    private final BookUpdate update;

    public BookLending(BookRepository books) {
        this.update = new BookUpdate(books);
    }

    public void lend(BookId id, Person borrower) {
        update.apply(id, book -> book.lendTo(borrower));
    }

    public void takeBack(BookId id) {
        update.apply(id, Book::returnFromBorrower);
    }

    public void borrow(BookId id, Person owner) {
        update.apply(id, book -> book.borrowFrom(owner));
    }

    public void giveBack(BookId id, ReturnDate date) {
        update.apply(id, book -> book.giveBackToOwner(date));
    }

    public void acquire(BookId id) {
        update.apply(id, Book::acquire);
    }
}
