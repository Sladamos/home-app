package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookNotFoundException;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Title;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

@Repository
public class JpaBookRepository implements BookRepository {

    private final BookJpaEntityRepository bookJpaEntityRepository;
    private final AuthorJpaEntityRepository authorJpaEntityRepository;
    private final GenreJpaEntityRepository genreJpaEntityRepository;
    private final BookPersistenceMapper bookPersistenceMapper;

    public JpaBookRepository(
            BookJpaEntityRepository bookJpaEntityRepository,
            AuthorJpaEntityRepository authorJpaEntityRepository,
            GenreJpaEntityRepository genreJpaEntityRepository,
            BookPersistenceMapper bookPersistenceMapper) {
        this.bookJpaEntityRepository = bookJpaEntityRepository;
        this.authorJpaEntityRepository = authorJpaEntityRepository;
        this.genreJpaEntityRepository = genreJpaEntityRepository;
        this.bookPersistenceMapper = bookPersistenceMapper;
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
    public void save(Book book) {
        BookSnapshot snapshot = book.snapshot();
        BookJpaEntity entity = bookJpaEntityRepository
                .findById(snapshot.id().value())
                .orElseGet(() -> new BookJpaEntity(snapshot.id().value()));
        bookPersistenceMapper.copyInto(snapshot, entity, authorsOf(snapshot.authors()), genresOf(snapshot.genres()));
        bookJpaEntityRepository.save(entity);
    }

    @Override
    public void remove(Book book) {
        bookJpaEntityRepository.deleteById(book.id().value());
    }

    private Set<AuthorJpaEntity> authorsOf(Set<AuthorName> names) {
        Map<String, AuthorJpaEntity> existing =
                authorJpaEntityRepository
                        .findAllByNameKeyIn(names.stream().map(AuthorName::key).toList())
                        .stream()
                        .collect(Collectors.toMap(AuthorJpaEntity::getNameKey, Function.identity()));
        return names.stream()
                .map(name -> existing.computeIfAbsent(
                        name.key(),
                        key -> authorJpaEntityRepository.save(
                                new AuthorJpaEntity(UUID.randomUUID(), name.value(), key))))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private Set<GenreJpaEntity> genresOf(Set<Genre> names) {
        Map<String, GenreJpaEntity> existing =
                genreJpaEntityRepository
                        .findAllByNameKeyIn(names.stream().map(Genre::key).toList())
                        .stream()
                        .collect(Collectors.toMap(GenreJpaEntity::getNameKey, Function.identity()));
        return names.stream()
                .map(name -> existing.computeIfAbsent(
                        name.key(),
                        key -> genreJpaEntityRepository.save(new GenreJpaEntity(UUID.randomUUID(), name.value(), key))))
                .collect(Collectors.toCollection(HashSet::new));
    }
}
