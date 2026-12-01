package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookReadingService {

    private final BookRepository bookRepository;

    public BookReadingService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public void changeReading(ChangeBookReadingCommand command) {
        Book book = bookRepository.get(command.bookId());
        book.changeReading(command.reading());
        bookRepository.save(book);
    }
}
