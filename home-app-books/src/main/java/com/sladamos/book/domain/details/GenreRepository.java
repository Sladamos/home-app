package com.sladamos.book.domain.details;

import java.util.Optional;

public interface GenreRepository {

    boolean exists(GenreId id);

    Optional<GenreId> findIdOf(Genre genre);

    void rename(GenreId id, Genre name);

    void moveBooksAndSeries(GenreId from, GenreId to);

    void remove(GenreId id);
}
