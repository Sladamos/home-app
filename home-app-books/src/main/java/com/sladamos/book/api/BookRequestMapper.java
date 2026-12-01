package com.sladamos.book.api;

import com.sladamos.book.api.request.CopyRequest;
import com.sladamos.book.api.request.DateRequest;
import com.sladamos.book.api.request.DetailsRequest;
import com.sladamos.book.api.request.EditBookRequest;
import com.sladamos.book.api.request.PersonOnDateRequest;
import com.sladamos.book.api.request.PutBookRequest;
import com.sladamos.book.api.request.ReadingRequest;
import com.sladamos.book.application.catalog.EditBook;
import com.sladamos.book.application.catalog.PutBook;
import com.sladamos.book.application.lending.BorrowBook;
import com.sladamos.book.application.lending.LendBook;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyOnShelf;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.details.Description;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.Isbn;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Publisher;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.exception.InvalidValueException;
import com.sladamos.book.domain.reading.NotRead;
import com.sladamos.book.domain.reading.ReadDate;
import com.sladamos.book.domain.reading.ReadingState;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BookRequestMapper {

    private static final DetailsRequest NO_DETAILS =
            new DetailsRequest(List.of(), null, null, null, null, null, Boolean.FALSE);

    private final Clock clock;

    public BookRequestMapper(Clock clock) {
        this.clock = clock;
    }

    public PutBook putBook(BookId id, PutBookRequest request) {
        Title title = new Title(request.title());
        Set<AuthorName> authors = authorsOf(request.authors());
        BookDetails details = detailsOf(request.details());
        CopyState copy = copyOf(request.copy());
        ReadingState reading = readingOf(request.reading());
        return new PutBook(id, title, authors, details, copy, reading, null);
    }

    public EditBook editBook(BookId id, EditBookRequest request) {
        Title title = new Title(request.title());
        Set<AuthorName> authors = authorsOf(request.authors());
        BookDetails details = detailsOf(request.details());
        return new EditBook(id, title, authors, details);
    }

    public LendBook lendBook(BookId id, PersonOnDateRequest request) {
        Person borrower = new Person(request.person());
        CopyDate lentOn = new CopyDate(request.date(), clock);
        return new LendBook(id, borrower, lentOn);
    }

    public BorrowBook borrowBook(BookId id, PersonOnDateRequest request) {
        Person owner = new Person(request.person());
        CopyDate borrowedOn = new CopyDate(request.date(), clock);
        return new BorrowBook(id, owner, borrowedOn);
    }

    public CopyDate copyDate(DateRequest request) {
        return new CopyDate(request.date(), clock);
    }

    public ReadDate readDate(DateRequest request) {
        LocalDate date = request == null ? null : request.date();
        return date == null ? null : new ReadDate(date, clock);
    }

    private Set<AuthorName> authorsOf(List<String> names) {
        List<String> given = names == null ? List.of() : names;
        return given.stream().map(AuthorName::new).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private BookDetails detailsOf(DetailsRequest request) {
        DetailsRequest given = request == null ? NO_DETAILS : request;
        List<String> genreNames = given.genres() == null ? List.of() : given.genres();
        Set<Genre> genres = genreNames.stream().map(Genre::new).collect(Collectors.toCollection(LinkedHashSet::new));
        Isbn isbn = textOrNull(given.isbn(), Isbn::new);
        Description description = textOrNull(given.description(), Description::new);
        Publisher publisher = textOrNull(given.publisher(), Publisher::new);
        PageCount pageCount = numberOrNull(given.pageCount(), PageCount::new);
        Rating rating = numberOrNull(given.rating(), Rating::new);
        boolean favorite = Boolean.TRUE.equals(given.favorite());
        return new BookDetails(genres, isbn, description, publisher, pageCount, rating, favorite);
    }

    private CopyState copyOf(CopyRequest request) {
        if (request == null) {
            return new CopyOnShelf();
        }
        if (request.status() == null) {
            throw new InvalidValueException("book.validation.copy");
        }
        Person person = textOrNull(request.person(), Person::new);
        CopyDate since = request.since() == null ? null : new CopyDate(request.since(), clock);
        return request.status().restore(person, since);
    }

    private ReadingState readingOf(ReadingRequest request) {
        if (request == null) {
            return new NotRead();
        }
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
