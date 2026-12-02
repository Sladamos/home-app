package com.sladamos.book.api.request;

import com.sladamos.book.application.shelf.BookShelf;
import com.sladamos.book.application.shelf.BookShelfSort;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.PaletteColor;

public record BookShelfPageRequest(
        BookShelf shelf,
        String search,
        PaletteColor color,
        Binding binding,
        String language,
        BookShelfSort sort,
        Integer page,
        Integer size) {}
