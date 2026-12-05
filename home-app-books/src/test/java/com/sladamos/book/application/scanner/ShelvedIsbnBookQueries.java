package com.sladamos.book.application.scanner;

import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.BookId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ShelvedIsbnBookQueries implements BookQueries {

    private final Set<String> shelvedIsbn13s;

    private final List<BookSummary> shelf;

    public ShelvedIsbnBookQueries(Set<String> shelvedIsbn13s, List<BookSummary> shelf) {
        this.shelvedIsbn13s = shelvedIsbn13s;
        this.shelf = shelf;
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
        return List.of();
    }

    @Override
    public Set<String> shelvedIsbn13s() {
        return shelvedIsbn13s;
    }
}
