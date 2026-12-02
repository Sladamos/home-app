package com.sladamos.book.infrastructure.backup;

import java.time.Instant;
import java.util.List;

public record BackupDocument(
        int formatVersion, Instant createdAt, List<BackedUpSeriesDocument> series, List<BackedUpBookDocument> books) {

    public BackupDocument {
        series = series == null ? List.of() : series;
    }
}
