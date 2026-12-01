package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.copy.ReturnDate;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BookPersistenceMapper {

    private final Clock clock;

    public BookPersistenceMapper(Clock clock) {
        this.clock = clock;
    }

    public Book toBook(BookJpaEntity entity) {
        return new Book(new BookSnapshot(
                new BookId(entity.getId()),
                new Title(entity.getTitle()),
                entity.getAuthors().stream()
                        .map(author -> new AuthorName(author.getName()))
                        .collect(Collectors.toSet()),
                entity.getGenres().stream()
                        .map(genre -> new Genre(genre.getName()))
                        .collect(Collectors.toSet()),
                Optional.ofNullable(entity.getIsbn()).map(Isbn::new).orElse(null),
                Optional.ofNullable(entity.getDescription())
                        .map(Description::new)
                        .orElse(null),
                Optional.ofNullable(entity.getPublisher()).map(Publisher::new).orElse(null),
                Optional.ofNullable(entity.getPageCount()).map(PageCount::new).orElse(null),
                Optional.ofNullable(entity.getRating()).map(Rating::new).orElse(null),
                entity.isFavorite(),
                Optional.ofNullable(entity.getCoverId()).map(CoverId::new).orElse(null),
                entity.getCopyStatus()
                        .restore(
                                Optional.ofNullable(entity.getCopyPerson())
                                        .map(Person::new)
                                        .orElse(null),
                                Optional.ofNullable(entity.getReturnedOn())
                                        .map(date -> new ReturnDate(date, clock))
                                        .orElse(null)),
                entity.getReadingStatus()
                        .restore(Optional.ofNullable(entity.getReadOn())
                                .map(date -> new ReadDate(date, clock))
                                .orElse(null)),
                entity.getTrashedAt()));
    }

    public void copyInto(
            BookSnapshot snapshot, BookJpaEntity entity, Set<AuthorJpaEntity> authors, Set<GenreJpaEntity> genres) {
        entity.setTitle(snapshot.title().value());
        entity.setAuthors(authors);
        entity.setGenres(genres);
        entity.setIsbn(Optional.ofNullable(snapshot.isbn()).map(Isbn::value).orElse(null));
        entity.setDescription(Optional.ofNullable(snapshot.description())
                .map(Description::value)
                .orElse(null));
        entity.setPublisher(
                Optional.ofNullable(snapshot.publisher()).map(Publisher::name).orElse(null));
        entity.setPageCount(
                Optional.ofNullable(snapshot.pageCount()).map(PageCount::value).orElse(null));
        entity.setRating(
                Optional.ofNullable(snapshot.rating()).map(Rating::value).orElse(null));
        entity.setFavorite(snapshot.favorite());
        entity.setCoverId(
                Optional.ofNullable(snapshot.cover()).map(CoverId::value).orElse(null));
        entity.setCopyStatus(snapshot.copy().status());
        entity.setCopyPerson(snapshot.copy().person().map(Person::name).orElse(null));
        entity.setReturnedOn(snapshot.copy().returnedOn().map(ReturnDate::value).orElse(null));
        entity.setReadingStatus(snapshot.reading().status());
        entity.setReadOn(snapshot.reading().finishedOn().map(ReadDate::value).orElse(null));
        entity.setTrashedAt(snapshot.trashedAt());
    }
}
