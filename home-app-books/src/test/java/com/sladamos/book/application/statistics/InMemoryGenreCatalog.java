package com.sladamos.book.application.statistics;

import com.sladamos.book.application.genre.GenreQueries;
import com.sladamos.book.application.genre.GenreView;
import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.details.GenreRepository;
import com.sladamos.book.domain.statistics.GenreNames;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public class InMemoryGenreCatalog implements GenreRepository, GenreQueries, GenreNames {

    private final Map<GenreId, Genre> genres = new LinkedHashMap<>();

    public GenreId add(Genre genre) {
        GenreId id = new GenreId(UUID.randomUUID());
        genres.put(id, genre);
        return id;
    }

    @Override
    public Genre nameOf(GenreId id) {
        return genres.get(id);
    }

    @Override
    public boolean exists(GenreId id) {
        return genres.containsKey(id);
    }

    @Override
    public Optional<GenreId> findIdOf(Genre genre) {
        return genres.entrySet().stream()
                .filter(entry -> entry.getValue().key().equals(genre.key()))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    @Override
    public void rename(GenreId id, Genre name) {
        genres.put(id, name);
    }

    @Override
    public void moveBooksAndSeries(GenreId from, GenreId to) {}

    @Override
    public void remove(GenreId id) {
        genres.remove(id);
    }

    @Override
    public List<GenreView> all() {
        return genres.entrySet().stream()
                .map(entry -> new GenreView(
                        entry.getKey().value(), entry.getValue().value(), 0, BigDecimal.ONE, BigDecimal.ONE))
                .toList();
    }
}
