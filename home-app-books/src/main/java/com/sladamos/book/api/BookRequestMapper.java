package com.sladamos.book.api;

import com.sladamos.book.api.request.BookCopyRequest;
import com.sladamos.book.api.request.BookDetailsRequest;
import com.sladamos.book.api.request.BookEditionRequest;
import com.sladamos.book.api.request.BookReadingRequest;
import com.sladamos.book.api.request.BookSeriesRequest;
import com.sladamos.book.api.request.BookShelfPageRequest;
import com.sladamos.book.api.request.PatchBookRequest;
import com.sladamos.book.api.request.PutBookRequest;
import com.sladamos.book.application.catalog.PatchBookCommand;
import com.sladamos.book.application.catalog.PutBookCommand;
import com.sladamos.book.application.shelf.BookShelf;
import com.sladamos.book.application.shelf.BookShelfFilter;
import com.sladamos.book.application.shelf.BookShelfPageQuery;
import com.sladamos.book.application.shelf.BookShelfSort;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyOnShelf;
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
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingState;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesPosition;
import java.time.Clock;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BookRequestMapper {

    private static final BookDetailsRequest NO_DETAILS =
            new BookDetailsRequest(List.of(), null, null, Boolean.FALSE, null, null, null);

    private static final BookEditionRequest NO_EDITION =
            new BookEditionRequest(null, null, null, null, null, null, null, Boolean.FALSE, null, null);

    private static final int FIRST_PAGE = 0;

    private static final int DEFAULT_PAGE_SIZE = 12;

    private final Clock clock;

    public BookRequestMapper(Clock clock) {
        this.clock = clock;
    }

    public PutBookCommand putBookCommand(BookId id, PutBookRequest request) {
        Title title = new Title(request.title());
        Authors authors = authorsOf(request.authorship(), request.authors());
        BookDetails details = detailsOf(request.details());
        CopyState copy = request.copy() == null ? new CopyOnShelf() : copyOf(request.copy());
        ReadingState reading = request.reading() == null ? new NotRead() : readingOf(request.reading());
        return new PutBookCommand(id, title, authors, details, copy, reading, null);
    }

    public PatchBookCommand patchBookCommand(BookId id, PatchBookRequest request) {
        Title title = request.title() == null ? null : new Title(request.title());
        boolean authorsGiven = request.authors() != null || request.authorship() != null;
        Authors authors = authorsGiven ? authorsOf(request.authorship(), request.authors()) : null;
        BookDetails details = request.details() == null ? null : detailsOf(request.details());
        CopyState copy = request.copy() == null ? null : copyOf(request.copy());
        ReadingState reading = request.reading() == null ? null : readingOf(request.reading());
        return new PatchBookCommand(id, title, authors, details, copy, reading);
    }

    public BookShelfPageQuery bookShelfPageQuery(BookShelfPageRequest request) {
        BookShelf shelf = Objects.requireNonNullElse(request.shelf(), BookShelf.ALL);
        BookShelfSort sort = Objects.requireNonNullElse(request.sort(), BookShelfSort.TITLE);
        int page = Objects.requireNonNullElse(request.page(), FIRST_PAGE);
        int size = Objects.requireNonNullElse(request.size(), DEFAULT_PAGE_SIZE);
        Language language = textOrNull(request.language(), Language::new);
        SeriesId series =
                Optional.ofNullable(request.series()).map(SeriesId::new).orElse(null);
        BookShelfFilter filter = new BookShelfFilter(
                shelf, request.reading(), request.search(), request.color(), request.binding(), language, series);
        return new BookShelfPageQuery(filter, sort, page, size);
    }

    private Authors authorsOf(Authorship authorship, List<String> names) {
        Authorship given = Objects.requireNonNullElse(authorship, Authorship.NAMED);
        List<String> givenNames = names == null ? List.of() : names;
        Set<AuthorName> authorNames =
                givenNames.stream().map(AuthorName::new).collect(Collectors.toCollection(LinkedHashSet::new));
        return new Authors(given, authorNames);
    }

    private BookDetails detailsOf(BookDetailsRequest request) {
        BookDetailsRequest given = request == null ? NO_DETAILS : request;
        List<String> genreNames = given.genres() == null ? List.of() : given.genres();
        Set<Genre> genres = genreNames.stream().map(Genre::new).collect(Collectors.toCollection(LinkedHashSet::new));
        Description description = textOrNull(given.description(), Description::new);
        Rating rating = numberOrNull(given.rating(), Rating::new);
        boolean favorite = Boolean.TRUE.equals(given.favorite());
        CoverColor coverColor =
                Optional.ofNullable(given.coverColor()).map(CoverColor::new).orElse(CoverColor.DEFAULT);
        Edition edition = editionOf(given.edition());
        SeriesPlacement series = given.series() == null ? null : seriesPlacementOf(given.series());
        return new BookDetails(genres, description, rating, favorite, coverColor, edition, series);
    }

    private SeriesPlacement seriesPlacementOf(BookSeriesRequest request) {
        if (request.id() == null) {
            throw new InvalidValueException("book.validation.series");
        }
        SeriesId series = new SeriesId(request.id());
        SeriesPosition position = new SeriesPosition(request.slot(), request.part());
        return new SeriesPlacement(series, position);
    }

    private Volume volumeOf(BookEditionRequest request) {
        if (request.volumeNumber() == null && request.volumeCount() == null) {
            return null;
        }
        if (request.volumeNumber() == null || request.volumeCount() == null) {
            throw new InvalidValueException("book.validation.volume");
        }
        return new Volume(request.volumeNumber(), request.volumeCount());
    }

    private Edition editionOf(BookEditionRequest request) {
        BookEditionRequest given = request == null ? NO_EDITION : request;
        Isbn isbn = textOrNull(given.isbn(), Isbn::new);
        Publisher publisher = textOrNull(given.publisher(), Publisher::new);
        PublicationDate publication = publicationOf(given);
        Language language = textOrNull(given.language(), Language::new);
        PageCount pageCount = numberOrNull(given.pageCount(), PageCount::new);
        boolean filmCover = Boolean.TRUE.equals(given.filmCover());
        Volume volume = volumeOf(given);
        return new Edition(isbn, publisher, publication, given.binding(), language, pageCount, filmCover, volume);
    }

    private PublicationDate publicationOf(BookEditionRequest request) {
        if (request.publicationYear() == null && request.publicationDate() == null) {
            return null;
        }
        if (request.publicationYear() == null) {
            return new PublicationDate(request.publicationDate());
        }
        return new PublicationDate(request.publicationYear(), request.publicationDate());
    }

    private CopyState copyOf(BookCopyRequest request) {
        if (request.status() == null) {
            throw new InvalidValueException("book.validation.copy");
        }
        Person person = textOrNull(request.person(), Person::new);
        CopyDate since = request.since() == null ? null : new CopyDate(request.since(), clock);
        return request.status().restore(person, since);
    }

    private ReadingState readingOf(BookReadingRequest request) {
        if (request.status() == null) {
            throw new InvalidValueException("book.validation.reading");
        }
        ReadDate finishedOn = request.finishedOn() == null ? null : new ReadDate(request.finishedOn(), clock);
        return request.status().restore(finishedOn);
    }

    private <T> T textOrNull(String text, Function<String, T> factory) {
        return text == null || text.isBlank() ? null : factory.apply(text);
    }

    private <T> T numberOrNull(Integer number, IntFunction<T> factory) {
        return number == null ? null : factory.apply(number);
    }
}
