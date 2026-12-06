package com.sladamos.book.application.statistics;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class AwardRanking {

    private final Comparator<ReadBook> bestFirst = Comparator.comparingInt(ReadBook::rating)
            .reversed()
            .thenComparing(Comparator.comparingInt(ReadBook::pages).reversed())
            .thenComparing(ReadBook::title);

    public List<ReadBook> ranked(List<ReadBook> books) {
        return books.stream().sorted(bestFirst).toList();
    }

    public Optional<ReadBook> leader(List<ReadBook> books) {
        if (tie(books)) {
            return Optional.empty();
        }
        return books.stream().min(bestFirst);
    }

    public boolean tie(List<ReadBook> books) {
        int best = books.stream().mapToInt(ReadBook::rating).max().orElse(0);
        long withBest = books.stream().filter(book -> book.rating() == best).count();
        return withBest > 1;
    }
}
