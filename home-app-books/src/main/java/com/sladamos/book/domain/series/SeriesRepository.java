package com.sladamos.book.domain.series;

import java.util.List;
import java.util.Optional;

public interface SeriesRepository {

    Optional<Series> findById(SeriesId id);

    Series get(SeriesId id);

    Optional<Series> findNamed(SeriesName name);

    List<Series> all();

    void save(Series series);

    void remove(SeriesId id);
}
