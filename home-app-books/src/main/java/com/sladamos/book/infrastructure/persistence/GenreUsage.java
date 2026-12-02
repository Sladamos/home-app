package com.sladamos.book.infrastructure.persistence;

import java.util.UUID;

public interface GenreUsage {

    UUID getId();

    String getName();

    long getBooks();
}
