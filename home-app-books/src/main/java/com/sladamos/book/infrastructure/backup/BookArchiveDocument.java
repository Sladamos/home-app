package com.sladamos.book.infrastructure.backup;

import java.time.Instant;
import java.util.List;

public record BookArchiveDocument(int formatVersion, Instant createdAt, List<ArchivedBookDocument> books) {}
