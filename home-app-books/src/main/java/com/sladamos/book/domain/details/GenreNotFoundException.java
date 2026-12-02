package com.sladamos.book.domain.details;

public class GenreNotFoundException extends RuntimeException {

    private final GenreId id;

    public GenreNotFoundException(GenreId id) {
        super("book.genre.notFound");
        this.id = id;
    }

    public String messageKey() {
        return "book.genre.notFound";
    }

    public GenreId id() {
        return id;
    }
}
