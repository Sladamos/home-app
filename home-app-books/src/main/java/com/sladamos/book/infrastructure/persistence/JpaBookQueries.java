package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.application.query.AuthorsView;
import com.sladamos.book.application.query.BookQueries;
import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.BookView;
import com.sladamos.book.application.query.CopyView;
import com.sladamos.book.application.query.CoverView;
import com.sladamos.book.application.query.DetailsView;
import com.sladamos.book.application.query.EditionView;
import com.sladamos.book.application.query.ReadingView;
import com.sladamos.book.application.query.RecordTimes;
import com.sladamos.book.application.query.SeriesPlacementView;
import com.sladamos.book.application.query.TrashView;
import com.sladamos.book.application.query.TrashedBook;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.details.Isbn;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class JpaBookQueries implements BookQueries {

    private final BookJpaEntityRepository bookJpaEntityRepository;
    private final Clock clock;
    private final LibraryChanges libraryChanges;
    private final KeptRead<List<BookSummary>> keptShelf = new KeptRead<>();
    private final KeptRead<List<TrashedBook>> keptTrash = new KeptRead<>();

    public JpaBookQueries(BookJpaEntityRepository bookJpaEntityRepository, Clock clock, LibraryChanges libraryChanges) {
        this.bookJpaEntityRepository = bookJpaEntityRepository;
        this.clock = clock;
        this.libraryChanges = libraryChanges;
    }

    @Override
    public List<BookSummary> shelf() {
        Optional<Long> version = libraryChanges.version();
        return keptShelf.valueFor(version, this::readShelf);
    }

    @Override
    public Optional<BookView> book(BookId id) {
        return bookJpaEntityRepository.findWithAuthorsAndGenresById(id.value()).map(this::toView);
    }

    @Override
    public List<TrashedBook> trash() {
        Optional<Long> version = libraryChanges.version();
        return keptTrash.valueFor(version, this::readTrash);
    }

    @Override
    public Set<String> shelvedIsbn13s() {
        return bookJpaEntityRepository.findAllShelvedIsbns().stream()
                .map(Isbn::new)
                .map(Isbn::isbn13Digits)
                .collect(Collectors.toSet());
    }

    private List<BookSummary> readShelf() {
        List<BookJpaEntity> books = bookJpaEntityRepository.findAllByTrashedAtIsNull();
        List<BookNameRow> authorRows = bookJpaEntityRepository.findShelvedAuthorNames();
        List<BookNameRow> genreRows = bookJpaEntityRepository.findShelvedGenreNames();
        ShelfNames shelfNames = new ShelfNames(namesByBook(authorRows), namesByBook(genreRows));
        return books.stream().map(book -> toSummary(book, shelfNames)).toList();
    }

    private List<TrashedBook> readTrash() {
        return bookJpaEntityRepository.findAllByTrashedAtIsNotNull().stream()
                .map(this::toTrashedBook)
                .toList();
    }

    private Map<UUID, List<String>> namesByBook(List<BookNameRow> rows) {
        return rows.stream()
                .collect(Collectors.groupingBy(
                        BookNameRow::getBookId,
                        Collectors.collectingAndThen(
                                Collectors.mapping(BookNameRow::getName, Collectors.toList()), names -> names.stream()
                                        .sorted(String.CASE_INSENSITIVE_ORDER)
                                        .toList())));
    }

    private TrashedBook toTrashedBook(BookJpaEntity book) {
        AuthorsView authors = authorsOf(book);
        CoverView cover = new CoverView(book.getCoverId(), book.getCoverColor(), book.getVolumeNumber());
        TrashView trash = trashOf(book);
        return new TrashedBook(book.getId(), book.getTitle(), authors, cover, trash);
    }

    private BookSummary toSummary(BookJpaEntity book, ShelfNames shelfNames) {
        AuthorsView authors = new AuthorsView(book.getAuthorship(), shelfNames.authorsOf(book.getId()));
        DetailsView details = detailsOf(book, shelfNames.genresOf(book.getId()));
        CopyView copy = copyOf(book);
        ReadingView reading = readingOf(book);
        RecordTimes times = timesOf(book);
        return new BookSummary(
                book.getId(), book.getTitle(), authors, details, copy, reading, book.getCoverId(), times);
    }

    private BookView toView(BookJpaEntity book) {
        AuthorsView authors = authorsOf(book);
        DetailsView details = detailsOf(book, sortedNames(book.getGenres(), GenreJpaEntity::getName));
        CopyView copy = copyOf(book);
        ReadingView reading = readingOf(book);
        TrashView trash = trashOf(book);
        RecordTimes times = timesOf(book);
        return new BookView(
                book.getId(), book.getTitle(), authors, details, copy, reading, book.getCoverId(), trash, times);
    }

    private DetailsView detailsOf(BookJpaEntity book, List<String> genres) {
        EditionView edition = editionOf(book);
        SeriesPlacementView series = seriesOf(book);
        return new DetailsView(
                genres,
                book.getDescription(),
                book.getRating(),
                book.isFavorite(),
                book.getCoverColor(),
                edition,
                series);
    }

    private SeriesPlacementView seriesOf(BookJpaEntity book) {
        SeriesJpaEntity series = book.getSeries();
        if (series == null) {
            return null;
        }
        return new SeriesPlacementView(
                series.getId(), series.getName(), book.getSeriesSlot(), book.getSeriesPart(), book.getSeriesOrder());
    }

    private EditionView editionOf(BookJpaEntity book) {
        return new EditionView(
                book.getIsbn(),
                book.getPublisher(),
                book.getPublicationYear(),
                book.getPublicationDate(),
                book.getBinding(),
                book.getLanguageCode(),
                book.getPageCount(),
                book.isFilmCover(),
                book.getVolumeNumber(),
                book.getVolumeCount());
    }

    private CopyView copyOf(BookJpaEntity book) {
        return new CopyView(book.getCopyStatus(), book.getCopyPerson(), book.getCopySince());
    }

    private ReadingView readingOf(BookJpaEntity book) {
        return new ReadingView(book.getReadingStatus(), book.getReadOn());
    }

    private TrashView trashOf(BookJpaEntity book) {
        return Optional.ofNullable(book.getTrashedAt())
                .map(trashedAt -> new TrashView(trashedAt, trashedAt.plus(Book.TRASH_RETENTION)))
                .orElse(null);
    }

    private RecordTimes timesOf(BookJpaEntity book) {
        Instant createdAt = instantOf(book.getCreatedAt());
        Instant modifiedAt = instantOf(book.getModifiedAt());
        return new RecordTimes(createdAt, modifiedAt);
    }

    private AuthorsView authorsOf(BookJpaEntity book) {
        List<String> names = sortedNames(book.getAuthors(), AuthorJpaEntity::getName);
        return new AuthorsView(book.getAuthorship(), names);
    }

    private <T> List<String> sortedNames(Collection<T> items, Function<T, String> name) {
        return items.stream().map(name).sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private Instant instantOf(LocalDateTime dateTime) {
        return Optional.ofNullable(dateTime)
                .map(value -> value.atZone(clock.getZone()).toInstant())
                .orElse(null);
    }
}
