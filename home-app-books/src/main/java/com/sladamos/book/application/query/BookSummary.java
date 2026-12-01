package com.sladamos.book.application.query;

import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record BookSummary(
        UUID id,
        String title,
        List<String> authors,
        List<String> genres,
        CopyStatus copyStatus,
        ReadingStatus readingStatus,
        Integer pageCount,
        Integer rating,
        boolean favorite,
        UUID coverId,
        Instant createdAt,
        Instant modifiedAt) {}
