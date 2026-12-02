package com.sladamos.book.application.series;

import com.sladamos.book.domain.series.SeriesId;
import java.util.List;
import java.util.Optional;

public interface SeriesQueries {

    List<SeriesView> all();

    Optional<SeriesView> series(SeriesId id);
}
