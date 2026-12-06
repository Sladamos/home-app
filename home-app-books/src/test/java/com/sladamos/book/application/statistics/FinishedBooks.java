package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.InMemoryBookRepository;
import com.sladamos.book.domain.InitialBookState;
import com.sladamos.book.domain.details.AuthorName;
import com.sladamos.book.domain.details.Authors;
import com.sladamos.book.domain.details.Edition;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.PageCount;
import com.sladamos.book.domain.details.Rating;
import com.sladamos.book.domain.details.Title;
import com.sladamos.book.domain.reading.ReadDate;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

public class FinishedBooks {

    private final InMemoryBookRepository bookRepository;

    private final Clock clock;

    public FinishedBooks(InMemoryBookRepository bookRepository, Clock clock) {
        this.bookRepository = bookRepository;
        this.clock = clock;
    }

    public Book unread(String title, int pages, String... genres) {
        InitialBookState state =
                new InitialBookState(new Title(title), new Authors(Set.of(new AuthorName("Frank Herbert"))));
        Book book = new Book(bookRepository.nextId(), state);
        book.changeEdition(new Edition(null, null, null, null, null, new PageCount(pages), false, null));
        Set<Genre> genreSet = Arrays.stream(genres).map(Genre::new).collect(Collectors.toSet());
        book.changeGenres(genreSet);
        bookRepository.save(book);
        return book;
    }

    public Book finished(String title, int pages, int stars, String finishedOn, String... genres) {
        Book book = unread(title, pages, genres);
        book.rate(new Rating(stars));
        book.finishReading(new ReadDate(LocalDate.parse(finishedOn), clock));
        bookRepository.save(book);
        return book;
    }
}
