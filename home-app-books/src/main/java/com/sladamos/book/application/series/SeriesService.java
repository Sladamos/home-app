package com.sladamos.book.application.series;

import com.sladamos.book.application.catalog.PutOutcome;
import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.exception.BookRuleViolationException;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesRepository;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SeriesService {

    private final SeriesRepository seriesRepository;
    private final BookRepository bookRepository;

    public SeriesService(SeriesRepository seriesRepository, BookRepository bookRepository) {
        this.seriesRepository = seriesRepository;
        this.bookRepository = bookRepository;
    }

    public PutOutcome put(PutSeriesCommand command) {
        Optional<Series> existing = seriesRepository.findById(command.id());
        if (existing.isPresent()) {
            Series series = existing.get();
            change(series, command.name(), command.mainGenres());
            return PutOutcome.ALREADY_EXISTED;
        }
        ensureNameIsFree(command.name(), command.id());
        Series series = new Series(command.id(), command.name(), command.mainGenres());
        seriesRepository.save(series);
        return PutOutcome.CREATED;
    }

    public void patch(PatchSeriesCommand command) {
        Series series = seriesRepository.get(command.id());
        change(series, command.name(), command.mainGenres());
        if (command.parts() != null) {
            renumber(series, command.parts());
        }
    }

    private void renumber(Series series, List<List<BookId>> parts) {
        List<Book> books = booksOf(series);
        Map<BookId, Integer> partsByBook = books.stream()
                .filter(book -> book.series().orElseThrow().isPart())
                .collect(Collectors.toMap(Book::id, this::partOf));
        Map<Integer, Integer> newParts = newPartNumbers(parts, partsByBook);
        for (Book book : books) {
            SeriesPlacement renumbered = book.series().orElseThrow().renumbered(newParts);
            book.placeInSeries(renumbered);
            bookRepository.save(book);
        }
    }

    private Map<Integer, Integer> newPartNumbers(List<List<BookId>> parts, Map<BookId, Integer> partsByBook) {
        Set<BookId> listed = parts.stream().flatMap(List::stream).collect(Collectors.toSet());
        long listedCount = parts.stream().mapToLong(List::size).sum();
        if (listedCount != listed.size() || !listed.equals(partsByBook.keySet())) {
            throw new BookRuleViolationException("book.series.order");
        }
        Map<Integer, Integer> newParts = new HashMap<>();
        for (int index = 0; index < parts.size(); index++) {
            Set<Integer> oldParts = new HashSet<>();
            parts.get(index).forEach(book -> oldParts.add(partsByBook.get(book)));
            if (oldParts.size() != 1 || newParts.put(oldParts.iterator().next(), index + 1) != null) {
                throw new BookRuleViolationException("book.series.order");
            }
        }
        return newParts;
    }

    private void change(Series series, SeriesName name, Set<Genre> mainGenres) {
        if (name != null) {
            ensureNameIsFree(name, series.id());
            series.rename(name);
        }
        if (mainGenres != null) {
            Set<Genre> previous = series.mainGenres();
            series.changeMainGenres(mainGenres);
            booksOf(series).forEach(book -> swapGenres(book, previous, mainGenres));
        }
        seriesRepository.save(series);
    }

    private void swapGenres(Book book, Set<Genre> previous, Set<Genre> mainGenres) {
        book.swapGenres(previous, mainGenres);
        bookRepository.save(book);
    }

    private List<Book> booksOf(Series series) {
        return bookRepository.inSeries(series.id()).stream()
                .filter(book -> !book.isInTrash())
                .toList();
    }

    private Integer partOf(Book book) {
        return book.series().map(SeriesPlacement::position).orElseThrow().part();
    }

    private void ensureNameIsFree(SeriesName name, SeriesId owner) {
        Optional<Series> named = seriesRepository.findNamed(name);
        named.filter(other -> !other.id().equals(owner)).ifPresent(other -> {
            throw new BookRuleViolationException("book.series.nameTaken");
        });
    }
}
