package com.sladamos.book.infrastructure.persistence;

import java.math.BigDecimal;
import java.util.UUID;

public interface GenreUsage {

    UUID getId();

    String getName();

    long getBooks();

    BigDecimal getReadingFactor();
}
