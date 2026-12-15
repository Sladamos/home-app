package com.sladamos.book.application.series;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.series.SeriesId;
import com.sladamos.book.domain.series.SeriesName;
import java.util.Set;

public record PatchSeriesCommand(SeriesId id, SeriesName name, Set<Genre> mainGenres, SeriesOrder order) {}
