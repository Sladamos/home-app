package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookSnapshot;
import java.util.Set;

public record BackedUpBook(BookSnapshot book, byte[] cover, Set<BookPart> blankParts) {

    public BackedUpBook {
        blankParts = Set.copyOf(blankParts);
    }

    public BackedUpBook(BookSnapshot book, byte[] cover) {
        this(book, cover, Set.of());
    }
}
