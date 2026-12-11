package com.sladamos.book.application.shelf;

import com.sladamos.book.domain.exception.InvalidValueException;

public record BookShelfPageQuery(BookShelfFilter filter, BookShelfSort sort, int page, int size) {

    public static final int MAX_SIZE = 1000;

    public BookShelfPageQuery {
        if (filter == null) {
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
    }
}
