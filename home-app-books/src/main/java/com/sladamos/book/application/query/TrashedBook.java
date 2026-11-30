package com.sladamos.book.application.query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TrashedBook(UUID id, String title, List<String> authors, Instant trashedAt, Instant purgeDueAt) {}
