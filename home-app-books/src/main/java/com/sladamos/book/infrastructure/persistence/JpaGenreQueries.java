package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
import com.sladamos.book.application.statistics.DefaultReadingFactors;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.statistics.ReadingFactor;
import java.math.BigDecimal;
import java.text.Collator;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class JpaGenreQueries implements GenreQueries {

    private static final Locale POLISH = Locale.of("pl");

    private final GenreJpaEntityRepository genreJpaEntityRepository;

    private final DefaultReadingFactors defaultReadingFactors;

    public JpaGenreQueries(
            GenreJpaEntityRepository genreJpaEntityRepository, DefaultReadingFactors defaultReadingFactors) {
        this.genreJpaEntityRepository = genreJpaEntityRepository;
        this.defaultReadingFactors = defaultReadingFactors;
    }

    @Override
    public List<GenreView> all() {
        Map<UUID, GenreView> genresById = new LinkedHashMap<>();
        List<GenreJpaEntity> seriesGenres = genreJpaEntityRepository.findSeriesGenres();
        seriesGenres.forEach(genre ->
                genresById.put(genre.getId(), viewOf(genre.getId(), genre.getName(), 0, genre.getReadingFactor())));
        List<GenreUsage> bookUsage = genreJpaEntityRepository.findBookUsage();
        bookUsage.forEach(usage -> genresById.put(usage.getId(), viewOf(usage)));
        Collator collator = Collator.getInstance(POLISH);
        return genresById.values().stream()
                .sorted(Comparator.comparing(GenreView::name, collator))
                .toList();
    }

    private GenreView viewOf(GenreUsage usage) {
        int books = Math.toIntExact(usage.getBooks());
        return viewOf(usage.getId(), usage.getName(), books, usage.getReadingFactor());
    }

    private GenreView viewOf(UUID id, String name, int books, BigDecimal chosenFactor) {
        ReadingFactor defaultFactor = defaultReadingFactors.of(new Genre(name));
        BigDecimal factor = chosenFactor == null ? defaultFactor.value() : chosenFactor;
        return new GenreView(id, name, books, factor, defaultFactor.value());
    }
}
