package com.sladamos.book.application.query;

import com.sladamos.book.domain.BookId;
import java.util.List;
import java.util.Optional;

public interface BookQueries {

    List<BookSummary> shelf();

    Optional<BookView> book(BookId id);

    List<TrashedBook> trash();
}
