package com.sladamos.book.api.request;

import com.sladamos.book.application.shelf.BookShelf;
import com.sladamos.book.application.shelf.BookShelfSort;

public record BookShelfPageRequest(BookShelf shelf, String search, BookShelfSort sort, Integer page, Integer size) {}
