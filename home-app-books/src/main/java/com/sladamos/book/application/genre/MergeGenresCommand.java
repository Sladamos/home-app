package com.sladamos.book.application.genre;

import com.sladamos.book.domain.details.GenreId;

public record MergeGenresCommand(GenreId genre, GenreId into) {}
