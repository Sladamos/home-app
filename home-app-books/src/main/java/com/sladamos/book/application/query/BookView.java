package com.sladamos.book.application.query;

import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BookView(
        UUID id,
        String title,
        List<String> authors,
        List<String> genres,
        String isbn,
        String description,
        String publisher,
        Integer pageCount,
        Integer rating,
        boolean favorite,
        CopyStatus copyStatus,
        String copyPerson,
        LocalDate copySince,
        ReadingStatus readingStatus,
        LocalDate readOn,
        UUID coverId,
        Instant trashedAt,
        Instant purgeDueAt,
        Instant createdAt,
        Instant modifiedAt) {}
