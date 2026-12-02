package com.sladamos.book.application.genre;

import java.util.UUID;

public record GenreView(UUID id, String name, int books) {}
