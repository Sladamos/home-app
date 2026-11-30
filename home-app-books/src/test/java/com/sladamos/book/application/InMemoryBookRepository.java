package com.sladamos.book.application;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.Title;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryBookRepository implements BookRepository {

    private final Map<BookId, Book> books = new LinkedHashMap<>();

    @Override
    public BookId nextId() {
        return new BookId(UUID.randomUUID());
    }

    @Override
    public Optional<Book> findById(BookId id) {
        return Optional.ofNullable(books.get(id));
    }

    @Override
    public List<Title> titles() {
        return books.values().stream().map(Book::title).toList();
    }

    @Override
    public List<Book> trashed() {
        return books.values().stream().filter(Book::isInTrash).toList();
    }

    @Override
    public void save(Book book) {
        books.put(book.id(), book);
    }

    @Override
    public void remove(Book book) {
        books.remove(book.id());
    }

    public int size() {
        return books.size();
    }
}
