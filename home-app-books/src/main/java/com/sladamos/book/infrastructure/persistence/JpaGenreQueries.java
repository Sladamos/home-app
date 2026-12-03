package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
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

    public JpaGenreQueries(GenreJpaEntityRepository genreJpaEntityRepository) {
        this.genreJpaEntityRepository = genreJpaEntityRepository;
    }

    @Override
    public List<GenreView> all() {
        Map<UUID, GenreView> genresById = new LinkedHashMap<>();
        List<GenreJpaEntity> seriesGenres = genreJpaEntityRepository.findSeriesGenres();
        seriesGenres.forEach(genre -> genresById.put(genre.getId(), new GenreView(genre.getId(), genre.getName(), 0)));
        List<GenreUsage> bookUsage = genreJpaEntityRepository.findBookUsage();
        bookUsage.forEach(usage -> genresById.put(usage.getId(), viewOf(usage)));
        Collator collator = Collator.getInstance(POLISH);
        return genresById.values().stream()
                .sorted(Comparator.comparing(GenreView::name, collator))
                .toList();
    }

    private GenreView viewOf(GenreUsage usage) {
        return new GenreView(usage.getId(), usage.getName(), Math.toIntExact(usage.getBooks()));
    }
}
