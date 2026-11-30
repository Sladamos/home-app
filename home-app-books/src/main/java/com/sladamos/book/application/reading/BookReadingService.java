package com.sladamos.book.application.reading;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.reading.ReadDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookReadingService {

    private final BookRepository bookRepository;

    public BookReadingService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public void start(BookId id) {
        Book book = bookRepository.get(id);
        book.startReading();
        bookRepository.save(book);
    }

    public void finish(BookId id, ReadDate date) {
        Book book = bookRepository.get(id);
        book.finishReading(date);
        bookRepository.save(book);
    }

    public void reset(BookId id) {
        Book book = bookRepository.get(id);
        book.resetReading();
        bookRepository.save(book);
    }
}
