package com.sladamos.book.application.genre;

import com.sladamos.book.domain.details.Genre;
import com.sladamos.book.domain.details.GenreId;

public record RenameGenreCommand(GenreId id, Genre name) {}
