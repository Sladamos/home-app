package com.sladamos.book.application.genre;

import java.math.BigDecimal;
import java.util.UUID;

public record GenreView(UUID id, String name, int books, BigDecimal readingFactor, BigDecimal defaultReadingFactor) {}
