package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.ReadDate;
import org.springframework.transaction.annotation.Transactional;

@Transactional
public class BookReadingService {

    private final BookRepository books;

    public BookReadingService(BookRepository books) {
        this.books = books;
    }

    public void start(BookId id) {
        Book book = books.get(id);
        book.startReading();
        books.save(book);
    }

    public void finish(BookId id, ReadDate date) {
        Book book = books.get(id);
        book.finishReading(date);
        books.save(book);
    }

    public void reset(BookId id) {
        Book book = books.get(id);
        book.resetReading();
        books.save(book);
    }
}
