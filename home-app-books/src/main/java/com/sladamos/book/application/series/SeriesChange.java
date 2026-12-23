package com.sladamos.book.application.series;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.series.SeriesName;
import java.util.Set;

public record SeriesChange(SeriesName name, Set<Genre> mainGenres) {}
