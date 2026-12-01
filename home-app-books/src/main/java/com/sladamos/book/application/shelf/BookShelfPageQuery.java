package com.sladamos.book.application.shelf;

import com.sladamos.book.domain.exception.InvalidValueException;

public record BookShelfPageQuery(BookShelf shelf, String text, BookShelfSort sort, int page, int size) {

    public static final int MAX_SIZE = 100;

    public BookShelfPageQuery {
        if (shelf == null) {
            throw new InvalidValueException("book.validation.shelf");
        }
        if (sort == null) {
            throw new InvalidValueException("book.validation.sort");
        }
        if (page < 0) {
            throw new InvalidValueException("book.validation.page");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidValueException("book.validation.pageSize");
        }
        text = text == null ? "" : text.strip();
    }
}
