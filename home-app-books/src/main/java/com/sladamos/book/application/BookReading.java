package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.ReadDate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class BookReading {

    private final BookUpdate update;

    public BookReading(BookRepository books) {
        this.update = new BookUpdate(books);
    }

    public void start(BookId id) {
        update.apply(id, Book::startReading);
    }

    public void finish(BookId id, ReadDate date) {
        update.apply(id, book -> book.finishReading(date));
    }

    public void reset(BookId id) {
        update.apply(id, Book::resetReading);
    }
}
