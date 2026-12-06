package com.sladamos.book.domain.statistics;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;

public interface GenreNames {

    Genre nameOf(GenreId id);
}
