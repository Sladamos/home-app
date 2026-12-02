package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.application.series.SeriesQueries;
import com.sladamos.book.application.series.SeriesView;
import com.sladamos.book.domain.series.SeriesId;
import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class JpaSeriesQueries implements SeriesQueries {

    private static final Locale POLISH = Locale.of("pl");

    private final SeriesJpaEntityRepository seriesJpaEntityRepository;
    private final BookJpaEntityRepository bookJpaEntityRepository;

    public JpaSeriesQueries(
            SeriesJpaEntityRepository seriesJpaEntityRepository, BookJpaEntityRepository bookJpaEntityRepository) {
        this.seriesJpaEntityRepository = seriesJpaEntityRepository;
        this.bookJpaEntityRepository = bookJpaEntityRepository;
    }

    @Override
    public List<SeriesView> all() {
        Map<UUID, Long> books = booksPerSeries();
        Collator collator = Collator.getInstance(POLISH);
        return seriesJpaEntityRepository.findAllBy().stream()
                .map(series -> toView(series, books))
                .sorted(Comparator.comparing(SeriesView::name, collator))
                .toList();
    }

    @Override
    public Optional<SeriesView> series(SeriesId id) {
        Map<UUID, Long> books = booksPerSeries();
        return seriesJpaEntityRepository.findWithGenresById(id.value()).map(series -> toView(series, books));
    }

    private Map<UUID, Long> booksPerSeries() {
        List<UUID> seriesIds = bookJpaEntityRepository.findAllSeriesIdsOfShelvedBooks();
        return seriesIds.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }

    private SeriesView toView(SeriesJpaEntity series, Map<UUID, Long> books) {
        List<String> genres = series.getGenres().stream()
                .map(GenreJpaEntity::getName)
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
        int count = Math.toIntExact(books.getOrDefault(series.getId(), 0L));
        return new SeriesView(series.getId(), series.getName(), genres, count);
    }
}
