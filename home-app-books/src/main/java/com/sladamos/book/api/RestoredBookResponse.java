package com.sladamos.book.api;

import java.util.UUID;

public record RestoredBookResponse(UUID id, String title, boolean hasIsbn) {}
