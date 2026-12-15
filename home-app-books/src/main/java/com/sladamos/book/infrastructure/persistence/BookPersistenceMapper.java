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
import com.sladamos.book.domain.details.Volume;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingState;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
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
        entity.setCoverColor(details.coverColor().value());
        copyEditionInto(details.edition(), entity);
        copySeriesPlacementInto(details.series(), entity);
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
        Optional<Volume> volume = Optional.ofNullable(edition.volume());
        entity.setVolumeNumber(volume.map(Volume::number).orElse(null));
        entity.setVolumeCount(volume.map(Volume::count).orElse(null));
    }

    private void copySeriesPlacementInto(SeriesPlacement placement, BookJpaEntity entity) {
        Optional<SeriesPlacement> series = Optional.ofNullable(placement);
        entity.setSeriesSlot(series.map(given -> given.position().slot()).orElse(null));
        entity.setSeriesPart(series.map(given -> given.position().part()).orElse(null));
        entity.setSeriesOrder(series.map(given -> given.position().order()).orElse(null));
    }

    private SeriesPlacement seriesPlacementOf(BookJpaEntity entity) {
        if (entity.getSeries() == null) {
            return null;
        }
        SeriesId series = new SeriesId(entity.getSeries().getId());
        SeriesPosition position =
                new SeriesPosition(entity.getSeriesSlot(), entity.getSeriesPart(), entity.getSeriesOrder());
        return new SeriesPlacement(series, position);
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
        CoverColor coverColor = new CoverColor(entity.getCoverColor());
        Edition edition = editionOf(entity);
        SeriesPlacement series = seriesPlacementOf(entity);
        return new BookDetails(genres, description, rating, entity.isFavorite(), coverColor, edition, series);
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
        Volume volume =
                entity.getVolumeNumber() == null ? null : new Volume(entity.getVolumeNumber(), entity.getVolumeCount());
        return new Edition(
                isbn, publisher, publication, entity.getBinding(), language, pageCount, entity.isFilmCover(), volume);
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
