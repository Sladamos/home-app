package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.CopyDate;
import com.sladamos.book.domain.copy.CopyState;
import com.sladamos.book.domain.copy.Person;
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
        List<String> authors =
                book.authors().stream().map(AuthorName::value).sorted().toList();
        List<String> genres =
                details.genres().stream().map(Genre::value).sorted().toList();
        return new BackedUpBookDocument(
                book.id().value(),
                book.title().value(),
                authors,
                genres,
                Optional.ofNullable(details.isbn()).map(Isbn::value).orElse(null),
                Optional.ofNullable(details.description())
                        .map(Description::value)
                        .orElse(null),
                Optional.ofNullable(details.publisher()).map(Publisher::name).orElse(null),
                Optional.ofNullable(details.pageCount()).map(PageCount::value).orElse(null),
                Optional.ofNullable(details.rating()).map(Rating::value).orElse(null),
                details.favorite(),
                details.coverColor().value(),
                book.copy().status(),
                book.copy().person().map(Person::name).orElse(null),
                book.copy().since().map(CopyDate::value).orElse(null),
                book.reading().status(),
                book.reading().finishedOn().map(ReadDate::value).orElse(null),
                book.trashedAt(),
                coverFile);
    }

    public BookSnapshot toSnapshot(BackedUpBookDocument document) {
        BookId id = new BookId(document.id());
        Title title = new Title(document.title());
        Set<AuthorName> authors =
                document.authors().stream().map(AuthorName::new).collect(Collectors.toSet());
        BookDetails details = detailsOf(document);
        CopyState copy = copyOf(document);
        ReadingState reading = readingOf(document);
        return new BookSnapshot(id, title, authors, details, null, copy, reading, document.trashedAt());
    }

    private BookDetails detailsOf(BackedUpBookDocument document) {
        Set<Genre> genres = document.genres().stream().map(Genre::new).collect(Collectors.toSet());
        Isbn isbn = Optional.ofNullable(document.isbn()).map(Isbn::new).orElse(null);
        Description description = Optional.ofNullable(document.description())
                .map(Description::new)
                .orElse(null);
        Publisher publisher =
                Optional.ofNullable(document.publisher()).map(Publisher::new).orElse(null);
        PageCount pageCount =
                Optional.ofNullable(document.pageCount()).map(PageCount::new).orElse(null);
        Rating rating = Optional.ofNullable(document.rating()).map(Rating::new).orElse(null);
        CoverColor coverColor =
                Optional.ofNullable(document.coverColor()).map(CoverColor::new).orElse(CoverColor.DEFAULT);
        return new BookDetails(
                genres, isbn, description, publisher, pageCount, rating, document.favorite(), coverColor);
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
