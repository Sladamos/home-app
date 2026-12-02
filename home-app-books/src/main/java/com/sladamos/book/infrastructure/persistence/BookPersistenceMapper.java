package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.CoverColor;
import com.sladamos.book.domain.details.CoverColors;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.Language;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.PublicationDate;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingState;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BookPersistenceMapper {

    private final Clock clock;
    private final CoverColorsColumn coverColorsColumn;

    public BookPersistenceMapper(Clock clock, CoverColorsColumn coverColorsColumn) {
        this.clock = clock;
        this.coverColorsColumn = coverColorsColumn;
    }

    public Book toBook(BookJpaEntity entity) {
        BookId id = new BookId(entity.getId());
        Title title = new Title(entity.getTitle());
        Authors authors = authorsOf(entity);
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
        entity.setAuthorship(snapshot.authors().authorship());
        entity.setDescription(Optional.ofNullable(details.description())
                .map(Description::value)
                .orElse(null));
        entity.setRating(
                Optional.ofNullable(details.rating()).map(Rating::value).orElse(null));
        entity.setFavorite(details.favorite());
        String coverColors = coverColorsColumn.toColumn(details.coverColors().colors());
        entity.setCoverColors(coverColors);
        copyEditionInto(details.edition(), entity);
        entity.setCoverId(
                Optional.ofNullable(snapshot.cover()).map(CoverId::value).orElse(null));
        entity.setCopyStatus(snapshot.copy().status());
        entity.setCopyPerson(snapshot.copy().person().map(Person::name).orElse(null));
        entity.setCopySince(snapshot.copy().since().map(CopyDate::value).orElse(null));
        entity.setReadingStatus(snapshot.reading().status());
        entity.setReadOn(snapshot.reading().finishedOn().map(ReadDate::value).orElse(null));
        entity.setTrashedAt(snapshot.trashedAt());
    }

    private void copyEditionInto(Edition edition, BookJpaEntity entity) {
        Optional<PublicationDate> publication = Optional.ofNullable(edition.publication());
        entity.setIsbn(Optional.ofNullable(edition.isbn()).map(Isbn::value).orElse(null));
        entity.setPublisher(
                Optional.ofNullable(edition.publisher()).map(Publisher::name).orElse(null));
        entity.setPublicationYear(publication.map(PublicationDate::year).orElse(null));
        entity.setPublicationDate(publication.flatMap(PublicationDate::exactDay).orElse(null));
        entity.setBinding(edition.binding());
        entity.setLanguageCode(
                Optional.ofNullable(edition.language()).map(Language::code).orElse(null));
        entity.setPageCount(
                Optional.ofNullable(edition.pageCount()).map(PageCount::value).orElse(null));
        entity.setFilmCover(edition.filmCover());
    }

    private Authors authorsOf(BookJpaEntity entity) {
        Set<AuthorName> names = entity.getAuthors().stream()
                .map(author -> new AuthorName(author.getName()))
                .collect(Collectors.toSet());
        return new Authors(entity.getAuthorship(), names);
    }

    private BookDetails detailsOf(BookJpaEntity entity) {
        Set<Genre> genres = entity.getGenres().stream()
                .map(genre -> new Genre(genre.getName()))
                .collect(Collectors.toSet());
        Description description = Optional.ofNullable(entity.getDescription())
                .map(Description::new)
                .orElse(null);
        Rating rating = Optional.ofNullable(entity.getRating()).map(Rating::new).orElse(null);
        List<CoverColor> colors = coverColorsColumn.fromColumn(entity.getCoverColors());
        CoverColors coverColors = new CoverColors(colors);
        Edition edition = editionOf(entity);
        return new BookDetails(genres, description, rating, entity.isFavorite(), coverColors, edition);
    }

    private Edition editionOf(BookJpaEntity entity) {
        Isbn isbn = Optional.ofNullable(entity.getIsbn()).map(Isbn::new).orElse(null);
        Publisher publisher =
                Optional.ofNullable(entity.getPublisher()).map(Publisher::new).orElse(null);
        PublicationDate publication = Optional.ofNullable(entity.getPublicationYear())
                .map(year -> new PublicationDate(year, entity.getPublicationDate()))
                .orElse(null);
        Language language =
                Optional.ofNullable(entity.getLanguageCode()).map(Language::new).orElse(null);
        PageCount pageCount =
                Optional.ofNullable(entity.getPageCount()).map(PageCount::new).orElse(null);
        return new Edition(
                isbn, publisher, publication, entity.getBinding(), language, pageCount, entity.isFilmCover());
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
