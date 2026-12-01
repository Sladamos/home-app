package com.sladamos.book.application.copy;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BookCopyService {

    private final BookRepository bookRepository;

    public BookCopyService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    public void changeCopy(ChangeBookCopyCommand command) {
        Book book = bookRepository.get(command.bookId());
        book.changeCopy(command.copy());
        bookRepository.save(book);
    }
}
