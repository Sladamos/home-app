package com.sladamos.book.application;

import java.time.Instant;
import java.util.List;

public record BookArchive(Instant createdAt, List<ArchivedBook> books) {}
