package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingState;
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
        BookId id = new BookId(entity.getId());
        Title title = new Title(entity.getTitle());
        Set<AuthorName> authors = authorsOf(entity);
        BookDetails details = detailsOf(entity);
        CoverId cover =
                Optional.ofNullable(entity.getCoverId()).map(CoverId::new).orElse(null);
        CopyState copy = copyOf(entity);
        ReadingState reading = readingOf(entity);
        BookSnapshot snapshot =
                new BookSnapshot(id, title, authors, details, cover, copy, reading, entity.getTrashedAt());
        return new Book(snapshot);
    }

    public void copyInto(BookSnapshot snapshot, BookJpaEntity entity) {
        BookDetails details = snapshot.details();
        entity.setTitle(snapshot.title().value());
        entity.setIsbn(Optional.ofNullable(details.isbn()).map(Isbn::value).orElse(null));
        entity.setDescription(Optional.ofNullable(details.description())
                .map(Description::value)
                .orElse(null));
        entity.setPublisher(
                Optional.ofNullable(details.publisher()).map(Publisher::name).orElse(null));
        entity.setPageCount(
                Optional.ofNullable(details.pageCount()).map(PageCount::value).orElse(null));
        entity.setRating(
                Optional.ofNullable(details.rating()).map(Rating::value).orElse(null));
        entity.setFavorite(details.favorite());
        entity.setCoverColor(details.coverColor().value());
        entity.setCoverId(
                Optional.ofNullable(snapshot.cover()).map(CoverId::value).orElse(null));
        entity.setCopyStatus(snapshot.copy().status());
        entity.setCopyPerson(snapshot.copy().person().map(Person::name).orElse(null));
        entity.setCopySince(snapshot.copy().since().map(CopyDate::value).orElse(null));
        entity.setReadingStatus(snapshot.reading().status());
        entity.setReadOn(snapshot.reading().finishedOn().map(ReadDate::value).orElse(null));
        entity.setTrashedAt(snapshot.trashedAt());
    }

    private Set<AuthorName> authorsOf(BookJpaEntity entity) {
        return entity.getAuthors().stream()
                .map(author -> new AuthorName(author.getName()))
                .collect(Collectors.toSet());
    }

    private BookDetails detailsOf(BookJpaEntity entity) {
        Set<Genre> genres = entity.getGenres().stream()
                .map(genre -> new Genre(genre.getName()))
                .collect(Collectors.toSet());
        Isbn isbn = Optional.ofNullable(entity.getIsbn()).map(Isbn::new).orElse(null);
        Description description = Optional.ofNullable(entity.getDescription())
                .map(Description::new)
                .orElse(null);
        Publisher publisher =
                Optional.ofNullable(entity.getPublisher()).map(Publisher::new).orElse(null);
        PageCount pageCount =
                Optional.ofNullable(entity.getPageCount()).map(PageCount::new).orElse(null);
        Rating rating = Optional.ofNullable(entity.getRating()).map(Rating::new).orElse(null);
        CoverColor coverColor = new CoverColor(entity.getCoverColor());
        return new BookDetails(
                genres, isbn, description, publisher, pageCount, rating, entity.isFavorite(), coverColor);
    }

    private CopyState copyOf(BookJpaEntity entity) {
        Person person =
                Optional.ofNullable(entity.getCopyPerson()).map(Person::new).orElse(null);
        CopyDate since = Optional.ofNullable(entity.getCopySince())
                .map(date -> new CopyDate(date, clock))
                .orElse(null);
        return entity.getCopyStatus().restore(person, since);
    }

    private ReadingState readingOf(BookJpaEntity entity) {
        ReadDate readOn = Optional.ofNullable(entity.getReadOn())
                .map(date -> new ReadDate(date, clock))
                .orElse(null);
        return entity.getReadingStatus().restore(readOn);
    }
}
