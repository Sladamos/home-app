package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.details.Genre;
import java.time.Year;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

public class ReadingLog {

    private final List<ReadBook> books;

    private final Map<Genre, Long> genreUse;

    public ReadingLog(List<ReadBook> books) {
        this.books = List.copyOf(books);
        this.genreUse = books.stream()
                .flatMap(book -> book.book().genres().stream())
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    public List<ReadBook> all() {
        return books;
    }

    public List<ReadBook> in(Year year) {
        return books.stream().filter(book -> book.year().equals(year)).toList();
    }

    public List<ReadBook> in(YearMonth month) {
        return books.stream().filter(book -> book.month().equals(month)).toList();
    }

    public List<Year> years() {
        return books.stream().map(ReadBook::year).distinct().sorted().toList();
    }

    public Optional<Year> firstYear() {
        return books.stream().map(ReadBook::year).min(Comparator.naturalOrder());
    }

    public Optional<Genre> mainGenreOf(ReadBook book) {
        Comparator<Genre> byUse = Comparator.comparing(genre -> genreUse.getOrDefault(genre, 0L));
        Comparator<Genre> mostUsedFirst = byUse.reversed().thenComparing(Genre::value);
        return book.book().genres().stream().min(mostUsedFirst);
    }

    public boolean anyIn(YearMonth month) {
        return books.stream().anyMatch(book -> book.month().equals(month));
    }
}
