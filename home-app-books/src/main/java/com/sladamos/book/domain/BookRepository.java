package com.sladamos.book.domain;

import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.SeriesId;
import java.util.List;
import java.util.Optional;

public interface BookRepository {

    BookId nextId();

    Optional<Book> findById(BookId id);

    Book get(BookId id);

    List<Book> all();

    List<Title> titles();

    List<Book> trashed();

    List<Book> inSeries(SeriesId series);

    void save(Book book);

    void remove(Book book);
}
