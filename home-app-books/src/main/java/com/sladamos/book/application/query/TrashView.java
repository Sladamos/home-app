package com.sladamos.book.application.query;

import java.time.Instant;

public record TrashView(Instant trashedAt, Instant purgeDueAt) {}
