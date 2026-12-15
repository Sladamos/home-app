package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Authorship;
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
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BackedUpBookDocumentMapper {

    private final Clock clock;

    public BackedUpBookDocumentMapper(Clock clock) {
        this.clock = clock;
    }

    public BackedUpBookDocument toDocument(BookSnapshot book, String coverFile) {
        BookDetails details = book.details();
        Edition edition = details.edition();
        Optional<PublicationDate> publication = Optional.ofNullable(edition.publication());
        List<String> authors =
                book.authors().names().stream().map(AuthorName::value).sorted().toList();
        List<String> genres =
                details.genres().stream().map(Genre::value).sorted().toList();
        Optional<SeriesPlacement> series = Optional.ofNullable(details.series());
        Optional<Volume> volume = Optional.ofNullable(edition.volume());
        return new BackedUpBookDocument(
                book.id().value(),
                book.title().value(),
                book.authors().authorship(),
                authors,
                genres,
                Optional.ofNullable(edition.isbn()).map(Isbn::value).orElse(null),
                Optional.ofNullable(details.description())
                        .map(Description::value)
                        .orElse(null),
                Optional.ofNullable(edition.publisher()).map(Publisher::name).orElse(null),
                publication.map(PublicationDate::year).orElse(null),
                publication.flatMap(PublicationDate::exactDay).orElse(null),
                edition.binding(),
                Optional.ofNullable(edition.language()).map(Language::code).orElse(null),
                Optional.ofNullable(edition.pageCount()).map(PageCount::value).orElse(null),
                edition.filmCover(),
                Optional.ofNullable(details.rating()).map(Rating::value).orElse(null),
                details.favorite(),
                details.coverColor().value(),
                series.map(placement -> placement.series().value()).orElse(null),
                series.map(placement -> placement.position().slot()).orElse(null),
                series.map(placement -> placement.position().part()).orElse(null),
                series.map(placement -> placement.position().order()).orElse(null),
                volume.map(Volume::number).orElse(null),
                volume.map(Volume::count).orElse(null),
                book.copy().status(),
                book.copy().person().map(Person::name).orElse(null),
                book.copy().since().map(CopyDate::value).orElse(null),
                book.reading().status(),
                book.reading().finishedOn().map(ReadDate::value).orElse(null),
                book.trashedAt(),
                coverFile);
    }

    public BackedUpSeriesDocument toDocument(Series series) {
        List<String> genres =
                series.mainGenres().stream().map(Genre::value).sorted().toList();
        return new BackedUpSeriesDocument(series.id().value(), series.name().value(), genres);
    }

    public Series toSeries(BackedUpSeriesDocument document) {
        SeriesId id = new SeriesId(document.id());
        SeriesName name = new SeriesName(document.name());
        List<String> genreNames = Optional.ofNullable(document.mainGenres()).orElse(List.of());
        Set<Genre> genres = genreNames.stream().map(Genre::new).collect(Collectors.toSet());
        return new Series(id, name, genres);
    }

    public BookSnapshot toSnapshot(BackedUpBookDocument document) {
        BookId id = new BookId(document.id());
        Title title = new Title(document.title());
        Authors authors = authorsOf(document);
        BookDetails details = detailsOf(document);
        CopyState copy = copyOf(document);
        ReadingState reading = readingOf(document);
        return new BookSnapshot(id, title, authors, details, null, copy, reading, document.trashedAt());
    }

    private Authors authorsOf(BackedUpBookDocument document) {
        Authorship authorship = Optional.ofNullable(document.authorship()).orElse(Authorship.NAMED);
        Set<AuthorName> names = document.authors().stream().map(AuthorName::new).collect(Collectors.toSet());
        return new Authors(authorship, names);
    }

    private BookDetails detailsOf(BackedUpBookDocument document) {
        Set<Genre> genres = document.genres().stream().map(Genre::new).collect(Collectors.toSet());
        Description description = Optional.ofNullable(document.description())
                .map(Description::new)
                .orElse(null);
        Rating rating = Optional.ofNullable(document.rating()).map(Rating::new).orElse(null);
        CoverColor coverColor = coverColorOf(document);
        Edition edition = editionOf(document);
        SeriesPlacement series = seriesPlacementOf(document);
        return new BookDetails(genres, description, rating, document.favorite(), coverColor, edition, series);
    }

    private SeriesPlacement seriesPlacementOf(BackedUpBookDocument document) {
        if (document.seriesId() == null) {
            return null;
        }
        SeriesId series = new SeriesId(document.seriesId());
        SeriesPosition position =
                new SeriesPosition(document.seriesSlot(), document.seriesPart(), document.seriesOrder());
        return new SeriesPlacement(series, position);
    }

    private CoverColor coverColorOf(BackedUpBookDocument document) {
        return Optional.ofNullable(document.coverColor()).map(CoverColor::new).orElse(CoverColor.DEFAULT);
    }

    private Edition editionOf(BackedUpBookDocument document) {
        Isbn isbn = Optional.ofNullable(document.isbn()).map(Isbn::new).orElse(null);
        Publisher publisher =
                Optional.ofNullable(document.publisher()).map(Publisher::new).orElse(null);
        PublicationDate publication = publicationOf(document);
        Language language =
                Optional.ofNullable(document.language()).map(Language::new).orElse(null);
        PageCount pageCount =
                Optional.ofNullable(document.pageCount()).map(PageCount::new).orElse(null);
        boolean filmCover = Boolean.TRUE.equals(document.filmCover());
        Volume volume =
                document.volumeNumber() == null ? null : new Volume(document.volumeNumber(), document.volumeCount());
        return new Edition(isbn, publisher, publication, document.binding(), language, pageCount, filmCover, volume);
    }

    private PublicationDate publicationOf(BackedUpBookDocument document) {
        if (document.publicationYear() == null) {
            return null;
        }
        return new PublicationDate(document.publicationYear(), document.publicationDate());
    }

    private CopyState copyOf(BackedUpBookDocument document) {
        Person person =
                Optional.ofNullable(document.copyPerson()).map(Person::new).orElse(null);
        CopyDate since = Optional.ofNullable(document.copySince())
                .map(date -> new CopyDate(date, clock))
                .orElse(null);
        return document.copyStatus().restore(person, since);
    }

    private ReadingState readingOf(BackedUpBookDocument document) {
        ReadDate readOn = Optional.ofNullable(document.readOn())
                .map(date -> new ReadDate(date, clock))
                .orElse(null);
        return document.readingStatus().restore(readOn);
    }
}
