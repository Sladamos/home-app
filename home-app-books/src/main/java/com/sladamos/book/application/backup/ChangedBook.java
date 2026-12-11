package com.sladamos.book.application.backup;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.Title;
import java.util.List;

public record ChangedBook(BookId id, Title title, List<BookPart> parts) {

    public ChangedBook {
        parts = List.copyOf(parts);
    }
}
