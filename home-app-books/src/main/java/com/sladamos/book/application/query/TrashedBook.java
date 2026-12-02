package com.sladamos.book.application.query;

import java.util.UUID;

public record TrashedBook(UUID id, String title, AuthorsView authors, TrashView trash) {}
