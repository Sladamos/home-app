package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.reading.ReadingStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BackedUpBookDocument(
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
        String coverColor,
        CopyStatus copyStatus,
        String copyPerson,
        LocalDate copySince,
        ReadingStatus readingStatus,
        LocalDate readOn,
        Instant trashedAt,
        String coverFile) {}
