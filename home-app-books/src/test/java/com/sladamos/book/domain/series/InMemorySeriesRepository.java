package com.sladamos.book.domain.series;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemorySeriesRepository implements SeriesRepository {

    private final Map<SeriesId, Series> seriesById = new LinkedHashMap<>();

    @Override
    public Optional<Series> findById(SeriesId id) {
        return Optional.ofNullable(seriesById.get(id));
    }

    @Override
    public Series get(SeriesId id) {
        return findById(id).orElseThrow(() -> new SeriesNotFoundException(id));
    }

    @Override
    public Optional<Series> findNamed(SeriesName name) {
        return seriesById.values().stream()
                .filter(series -> series.name().key().equals(name.key()))
                .findFirst();
    }

    @Override
    public List<Series> all() {
        return List.copyOf(seriesById.values());
    }

    @Override
    public void save(Series series) {
        seriesById.put(series.id(), series);
    }

    @Override
    public void remove(SeriesId id) {
        seriesById.remove(id);
    }
}
