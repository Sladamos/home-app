package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.BookId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ShelfBookQueries implements BookQueries {

    private final List<BookSummary> shelf;

    private final List<TrashedBook> trash;

    public ShelfBookQueries(List<BookSummary> shelf, List<TrashedBook> trash) {
        this.shelf = shelf;
        this.trash = trash;
    }

    @Override
    public List<BookSummary> shelf() {
        return shelf;
    }

    @Override
    public Optional<BookView> book(BookId id) {
        return Optional.empty();
    }

    @Override
    public List<TrashedBook> trash() {
        return trash;
    }

    @Override
    public Set<String> shelvedIsbn13s() {
        return Set.of();
    }
}
