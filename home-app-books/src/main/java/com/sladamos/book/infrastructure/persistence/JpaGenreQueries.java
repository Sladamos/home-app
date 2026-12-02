package com.sladamos.book.infrastructure.persistence;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
import java.text.Collator;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
        Map<String, Integer> booksByGenre = new HashMap<>();
        List<String> seriesGenres = genreJpaEntityRepository.findSeriesGenreNames();
        seriesGenres.forEach(name -> booksByGenre.put(name, 0));
        List<GenreUsage> bookUsage = genreJpaEntityRepository.findShelvedBookUsage();
        bookUsage.forEach(usage -> booksByGenre.put(usage.getName(), Math.toIntExact(usage.getBooks())));
        Collator collator = Collator.getInstance(POLISH);
        return booksByGenre.entrySet().stream()
                .map(entry -> new GenreView(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(GenreView::name, collator))
                .toList();
    }
}
