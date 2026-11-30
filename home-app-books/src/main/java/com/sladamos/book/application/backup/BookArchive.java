package com.sladamos.book.application.backup;

import java.time.Instant;
import java.util.List;

public record BookArchive(Instant createdAt, List<ArchivedBook> books) {}
