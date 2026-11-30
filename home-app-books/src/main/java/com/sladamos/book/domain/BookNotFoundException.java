package com.sladamos.book.domain;

public class BookNotFoundException extends RuntimeException {

    private final BookId id;

    public BookNotFoundException(BookId id) {
        super("book.notFound");
        this.id = id;
    }

    public String messageKey() {
        return "book.notFound";
    }

    public BookId id() {
        return id;
    }
}
