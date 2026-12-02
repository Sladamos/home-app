package com.sladamos.book.domain.series;

public class SeriesNotFoundException extends RuntimeException {

    private final SeriesId id;

    public SeriesNotFoundException(SeriesId id) {
        super("book.series.notFound");
        this.id = id;
    }

    public String messageKey() {
        return "book.series.notFound";
    }

    public SeriesId id() {
        return id;
    }
}
