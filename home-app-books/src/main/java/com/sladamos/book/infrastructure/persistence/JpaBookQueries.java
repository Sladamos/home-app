package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class JpaBookQueries implements BookQueries {

    private final BookJpaEntityRepository bookJpaEntityRepository;
    private final Clock clock;

    public JpaBookQueries(BookJpaEntityRepository bookJpaEntityRepository, Clock clock) {
        this.bookJpaEntityRepository = bookJpaEntityRepository;
        this.clock = clock;
    }

    @Override
    public List<BookSummary> shelf() {
        return bookJpaEntityRepository.findAllByTrashedAtIsNull().stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    public Optional<BookView> book(BookId id) {
        return bookJpaEntityRepository.findWithAuthorsAndGenresById(id.value()).map(this::toView);
    }

    @Override
    public List<TrashedBook> trash() {
        return bookJpaEntityRepository.findAllByTrashedAtIsNotNull().stream()
                .map(book -> new TrashedBook(
                        book.getId(),
                        book.getTitle(),
                        authorsOf(book),
                        book.getTrashedAt(),
                        purgeDueAt(book.getTrashedAt())))
                .toList();
    }

    private BookSummary toSummary(BookJpaEntity book) {
        return new BookSummary(
                book.getId(),
                book.getTitle(),
                authorsOf(book),
                sortedNames(book.getGenres(), GenreJpaEntity::getName),
                book.getCopyStatus(),
                book.getReadingStatus(),
                book.getPageCount(),
                book.getRating(),
                book.isFavorite(),
                book.getCoverId(),
                instantOf(book.getCreatedAt()),
                instantOf(book.getModifiedAt()));
    }

    private BookView toView(BookJpaEntity book) {
        return new BookView(
                book.getId(),
                book.getTitle(),
                authorsOf(book),
                sortedNames(book.getGenres(), GenreJpaEntity::getName),
                book.getIsbn(),
                book.getDescription(),
                book.getPublisher(),
                book.getPageCount(),
                book.getRating(),
                book.isFavorite(),
                book.getCopyStatus(),
                book.getCopyPerson(),
                book.getCopySince(),
                book.getReadingStatus(),
                book.getReadOn(),
                book.getCoverId(),
                book.getTrashedAt(),
                purgeDueAt(book.getTrashedAt()),
                instantOf(book.getCreatedAt()),
                instantOf(book.getModifiedAt()));
    }

    private List<String> authorsOf(BookJpaEntity book) {
        return sortedNames(book.getAuthors(), AuthorJpaEntity::getName);
    }

    private <T> List<String> sortedNames(Collection<T> items, Function<T, String> name) {
        return items.stream().map(name).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private Instant purgeDueAt(Instant trashedAt) {
        return Optional.ofNullable(trashedAt)
                .map(trashed -> trashed.plus(Book.TRASH_RETENTION))
                .orElse(null);
    }

    private Instant instantOf(LocalDateTime dateTime) {
        return Optional.ofNullable(dateTime)
                .map(value -> value.atZone(clock.getZone()).toInstant())
                .orElse(null);
    }
}
