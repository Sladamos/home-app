package com.sladamos.book.api.request;

import com.sladamos.book.application.shelf.BookShelf;
import com.sladamos.book.application.shelf.BookShelfSort;
import com.sladamos.book.application.shelf.ReadingShelf;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.details.PaletteColor;
import java.util.UUID;

public record BookShelfPageRequest(
        BookShelf shelf,
        ReadingShelf reading,
        String search,
        PaletteColor color,
        Binding binding,
        String language,
        UUID series,
        BookShelfSort sort,
        Integer page,
        Integer size) {}
