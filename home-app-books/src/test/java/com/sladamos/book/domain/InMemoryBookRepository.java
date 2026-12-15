package com.sladamos.book.domain;

import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryBookRepository implements BookRepository {

    private final Map<BookId, Book> booksById = new LinkedHashMap<>();
    private final List<BookId> savedBooks = new ArrayList<>();

    @Override
    public BookId nextId() {
        return new BookId(UUID.randomUUID());
    }

    @Override
    public Optional<Book> findById(BookId id) {
        return Optional.ofNullable(booksById.get(id));
    }

    @Override
    public Book get(BookId id) {
        return findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    @Override
    public List<Book> all() {
        return List.copyOf(booksById.values());
    }

    @Override
    public List<Title> titles() {
        return booksById.values().stream().map(Book::title).toList();
    }

    @Override
    public List<Book> trashed() {
        return booksById.values().stream().filter(Book::isInTrash).toList();
    }

    @Override
    public List<Book> inSeries(SeriesId series) {
        return booksById.values().stream()
                .filter(book -> book.series()
                        .map(SeriesPlacement::series)
                        .filter(series::equals)
                        .isPresent())
                .toList();
    }

    @Override
    public void save(Book book) {
        booksById.put(book.id(), book);
        savedBooks.add(book.id());
    }

    @Override
    public void remove(Book book) {
        booksById.remove(book.id());
    }

    public int size() {
        return booksById.size();
    }

    public List<BookId> savedBooks() {
        return List.copyOf(savedBooks);
    }

    public void forgetSaves() {
        savedBooks.clear();
    }
}
