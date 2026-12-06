package com.sladamos.book.application.shelf;

import com.sladamos.book.application.query.BookSummary;
import com.sladamos.book.application.query.SeriesPlacementView;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public class SeriesStacks {

    private static final int COVERS = 3;

    private static final int SMALLEST_STACK = 2;

    private final Comparator<BookSummary> readingOrder;

    private final Collator collator;

    public SeriesStacks(Comparator<BookSummary> readingOrder, Collator collator) {
        this.readingOrder = readingOrder;
        this.collator = collator;
    }

    public List<ShelfEntry> entriesOf(List<BookSummary> sortedBooks, BookShelfSort sort) {
        Map<UUID, List<BookSummary>> booksBySeries = sortedBooks.stream()
                .filter(book -> seriesOf(book).isPresent())
                .collect(Collectors.groupingBy(
                        book -> seriesOf(book).orElseThrow().id(), LinkedHashMap::new, Collectors.toList()));
        Set<UUID> stacked = new HashSet<>();
        List<ShelfEntry> entries = new ArrayList<>();
        for (BookSummary book : sortedBooks) {
            Optional<UUID> series = seriesOf(book).map(SeriesPlacementView::id);
            List<BookSummary> members = series.map(booksBySeries::get).orElse(List.of(book));
            if (members.size() < SMALLEST_STACK) {
                entries.add(new ShelfEntry(book, null));
            } else if (stacked.add(series.orElseThrow())) {
                entries.add(new ShelfEntry(null, stackOf(members)));
            }
        }
        if (sort == BookShelfSort.TITLE) {
            return entries.stream()
                    .sorted(Comparator.comparing(this::labelOf, collator))
                    .toList();
        }
        return entries;
    }

    private SeriesStack stackOf(List<BookSummary> members) {
        List<BookSummary> inReadingOrder = members.stream().sorted(readingOrder).toList();
        SeriesPlacementView series = seriesOf(inReadingOrder.getFirst()).orElseThrow();
        long finished = members.stream()
                .filter(book -> book.reading().status() == ReadingStatus.FINISHED)
                .count();
        List<BookSummary> firstBooks = inReadingOrder.stream().limit(COVERS).toList();
        List<String> authors = inReadingOrder.stream()
                .flatMap(book -> book.authors().names().stream())
                .distinct()
                .toList();
        return new SeriesStack(
                series.id(), series.name(), members.size(), Math.toIntExact(finished), firstBooks, authors);
    }

    private String labelOf(ShelfEntry entry) {
        return entry.series() == null ? entry.book().title() : entry.series().name();
    }

    private Optional<SeriesPlacementView> seriesOf(BookSummary book) {
        return Optional.ofNullable(book.details().series());
    }
}
