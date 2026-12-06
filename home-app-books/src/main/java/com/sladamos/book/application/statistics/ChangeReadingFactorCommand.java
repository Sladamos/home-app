package com.sladamos.book.application.statistics;

import com.sladamos.book.domain.details.GenreId;
import com.sladamos.book.domain.statistics.ReadingFactor;

public record ChangeReadingFactorCommand(GenreId genre, ReadingFactor factor) {}
