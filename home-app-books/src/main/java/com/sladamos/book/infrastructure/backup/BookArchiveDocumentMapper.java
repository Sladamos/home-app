package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.copy.Person;
import com.sladamos.book.domain.copy.ReturnDate;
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
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class BookArchiveDocumentMapper {

    private final Clock clock;

    public BookArchiveDocumentMapper(Clock clock) {
        this.clock = clock;
    }

    public ArchivedBookDocument toDocument(BookSnapshot book, String coverFile) {
        return new ArchivedBookDocument(
                book.id().value(),
                book.title().value(),
                book.authors().stream().map(AuthorName::value).sorted().toList(),
                book.genres().stream().map(Genre::value).sorted().toList(),
                Optional.ofNullable(book.isbn()).map(Isbn::value).orElse(null),
                Optional.ofNullable(book.description()).map(Description::value).orElse(null),
                Optional.ofNullable(book.publisher()).map(Publisher::name).orElse(null),
                Optional.ofNullable(book.pageCount()).map(PageCount::value).orElse(null),
                Optional.ofNullable(book.rating()).map(Rating::value).orElse(null),
                book.favorite(),
                book.copy().status(),
                book.copy().person().map(Person::name).orElse(null),
                book.copy().returnedOn().map(ReturnDate::value).orElse(null),
                book.reading().status(),
                book.reading().finishedOn().map(ReadDate::value).orElse(null),
                book.trashedAt(),
                coverFile);
    }

    public BookSnapshot toSnapshot(ArchivedBookDocument document) {
        return new BookSnapshot(
                new BookId(document.id()),
                new Title(document.title()),
                document.authors().stream().map(AuthorName::new).collect(Collectors.toSet()),
                document.genres().stream().map(Genre::new).collect(Collectors.toSet()),
                Optional.ofNullable(document.isbn()).map(Isbn::new).orElse(null),
                Optional.ofNullable(document.description())
                        .map(Description::new)
                        .orElse(null),
                Optional.ofNullable(document.publisher()).map(Publisher::new).orElse(null),
                Optional.ofNullable(document.pageCount()).map(PageCount::new).orElse(null),
                Optional.ofNullable(document.rating()).map(Rating::new).orElse(null),
                document.favorite(),
                null,
                document.copyStatus()
                        .restore(
                                Optional.ofNullable(document.copyPerson())
                                        .map(Person::new)
                                        .orElse(null),
                                Optional.ofNullable(document.returnedOn())
                                        .map(date -> new ReturnDate(date, clock))
                                        .orElse(null)),
                document.readingStatus()
                        .restore(Optional.ofNullable(document.readOn())
                                .map(date -> new ReadDate(date, clock))
                                .orElse(null)),
                document.trashedAt());
    }
}
