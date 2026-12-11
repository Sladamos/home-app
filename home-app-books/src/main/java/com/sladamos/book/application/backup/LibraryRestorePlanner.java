package com.sladamos.book.application.backup;

import com.sladamos.book.domain.Book;
import com.sladamos.book.domain.BookId;
import com.sladamos.book.domain.BookRepository;
import com.sladamos.book.domain.BookSnapshot;
import com.sladamos.book.domain.details.BookDetails;
import com.sladamos.book.domain.series.Series;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesPlacement;
import com.sladamos.book.domain.series.SeriesRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class LibraryRestorePlanner {

    private final BookRepository bookRepository;
    private final SeriesRepository seriesRepository;
    private final BlankPartsMerge blankPartsMerge;

    public LibraryRestorePlanner(
            BookRepository bookRepository, SeriesRepository seriesRepository, BlankPartsMerge blankPartsMerge) {
        this.bookRepository = bookRepository;
        this.seriesRepository = seriesRepository;
        this.blankPartsMerge = blankPartsMerge;
    }

    public LibraryRestorePlan planOf(BackedUpLibrary library) {
        Map<SeriesId, SeriesId> seriesIds = new HashMap<>();
        List<Series> seriesToSave = new ArrayList<>();
        for (Series series : library.series()) {
            Optional<Series> kept = keptInsteadOf(series, library.withCovers());
            SeriesId seriesId = kept.map(Series::id).orElse(series.id());
            seriesIds.put(series.id(), seriesId);
            if (kept.isEmpty()) {
                seriesToSave.add(series);
            }
        }
        Map<BookId, BookSnapshot> currentBooks = bookRepository.all().stream()
                .map(Book::snapshot)
                .collect(Collectors.toMap(BookSnapshot::id, Function.identity()));
        List<PlannedBook> books = library.books().stream()
                .map(book -> {
                    BookSnapshot loaded = withSeriesFrom(seriesIds, book.book());
                    BackedUpBook placed = new BackedUpBook(loaded, book.cover(), book.blankParts());
                    return planned(placed, currentBooks);
                })
                .toList();
        return new LibraryRestorePlan(seriesToSave, books);
    }

    private Optional<Series> keptInsteadOf(Series series, boolean fullBackup) {
        Optional<Series> sameNameElsewhere = seriesRepository
                .findNamed(series.name())
                .filter(other -> !other.id().equals(series.id()));
        if (sameNameElsewhere.isPresent() || fullBackup) {
            return sameNameElsewhere;
        }
        return seriesRepository.findById(series.id());
    }

    private PlannedBook planned(BackedUpBook backedUp, Map<BookId, BookSnapshot> currentBooks) {
        BookSnapshot loaded = backedUp.book();
        Optional<BookSnapshot> current = Optional.ofNullable(currentBooks.get(loaded.id()));
        BookSnapshot planned = current.map(book -> new BookVersions(book, loaded))
                .map(versions -> blankPartsMerge.merged(versions, backedUp.blankParts()))
                .orElse(loaded);
        return new PlannedBook(current, planned, backedUp.cover());
    }

    private BookSnapshot withSeriesFrom(Map<SeriesId, SeriesId> seriesIds, BookSnapshot book) {
        BookDetails details = book.details();
        SeriesPlacement placement = details.series();
        if (placement == null) {
            return book;
        }
        SeriesId series = seriesIds.get(placement.series());
        SeriesPlacement restoredPlacement = series == null ? null : placement.movedTo(series);
        BookDetails restoredDetails = details.withSeries(restoredPlacement);
        return book.withDetails(restoredDetails);
    }
}
