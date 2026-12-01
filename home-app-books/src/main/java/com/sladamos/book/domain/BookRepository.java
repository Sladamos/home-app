package com.sladamos.book.domain;

import com.sladamos.book.domain.details.Title;
import java.util.List;
import java.util.Optional;

public interface BookRepository {

    BookId nextId();

    Optional<Book> findById(BookId id);

    default Book get(BookId id) {
        return findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> all();

    List<Title> titles();

    List<Book> trashed();

    void save(Book book);

    void remove(Book book);
}
