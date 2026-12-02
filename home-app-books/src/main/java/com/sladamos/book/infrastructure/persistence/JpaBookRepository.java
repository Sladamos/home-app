package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
public class JpaBookRepository implements BookRepository {

    private final BookJpaEntityRepository bookJpaEntityRepository;
    private final AuthorAndGenreRegistry authorAndGenreRegistry;
    private final BookPersistenceMapper bookPersistenceMapper;
    private final SeriesJpaEntityRepository seriesJpaEntityRepository;

    public JpaBookRepository(
            BookJpaEntityRepository bookJpaEntityRepository,
            AuthorAndGenreRegistry authorAndGenreRegistry,
            BookPersistenceMapper bookPersistenceMapper,
            SeriesJpaEntityRepository seriesJpaEntityRepository) {
        this.bookJpaEntityRepository = bookJpaEntityRepository;
        this.authorAndGenreRegistry = authorAndGenreRegistry;
        this.bookPersistenceMapper = bookPersistenceMapper;
        this.seriesJpaEntityRepository = seriesJpaEntityRepository;
    }

    @Override
    public BookId nextId() {
        return new BookId(UUID.randomUUID());
    }

    @Override
    public Optional<Book> findById(BookId id) {
        return bookJpaEntityRepository.findWithAuthorsAndGenresById(id.value()).map(bookPersistenceMapper::toBook);
    }

    @Override
    public Book get(BookId id) {
        return findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    @Override
    public List<Book> all() {
        return bookJpaEntityRepository.findAllBy().stream()
                .map(bookPersistenceMapper::toBook)
                .toList();
    }

    @Override
    public List<Title> titles() {
        return bookJpaEntityRepository.findAllTitles().stream().map(Title::new).toList();
    }

    @Override
    public List<Book> trashed() {
        return bookJpaEntityRepository.findAllByTrashedAtIsNotNull().stream()
                .map(bookPersistenceMapper::toBook)
                .toList();
    }

    @Override
    public List<Book> inSeries(SeriesId series) {
        return bookJpaEntityRepository.findAllBySeriesId(series.value()).stream()
                .map(bookPersistenceMapper::toBook)
                .toList();
    }

    @Override
    public void save(Book book) {
        BookSnapshot snapshot = book.snapshot();
        UUID id = snapshot.id().value();
        BookJpaEntity entity = bookJpaEntityRepository.findById(id).orElseGet(() -> new BookJpaEntity(id));
        bookPersistenceMapper.copyInto(snapshot, entity);
        Set<AuthorJpaEntity> authors =
                authorAndGenreRegistry.authorsNamed(snapshot.authors().names());
        Set<GenreJpaEntity> genres =
                authorAndGenreRegistry.genresNamed(snapshot.details().genres());
        entity.setAuthors(authors);
        entity.setGenres(genres);
        SeriesJpaEntity series = Optional.ofNullable(snapshot.details().series())
                .map(SeriesPlacement::series)
                .map(SeriesId::value)
                .map(seriesJpaEntityRepository::getReferenceById)
                .orElse(null);
        entity.setSeries(series);
        bookJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(Book book) {
        bookJpaEntityRepository.deleteById(book.id().value());
    }
}
