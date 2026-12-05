package com.sladamos.book.application.scanner;

import java.util.UUID;

public record CoveredBook(UUID id, String title, UUID coverId) {}
