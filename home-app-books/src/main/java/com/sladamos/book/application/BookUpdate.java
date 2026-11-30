package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import java.util.function.Consumer;

class BookUpdate {

    private final BookRepository books;

    BookUpdate(BookRepository books) {
        this.books = books;
    }

    void apply(BookId id, Consumer<Book> change) {
        Book book = books.get(id);
        change.accept(book);
        books.save(book);
    }
}
