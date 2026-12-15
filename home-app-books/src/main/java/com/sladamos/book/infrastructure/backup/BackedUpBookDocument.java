package com.sladamos.book.infrastructure.backup;

import com.sladamos.book.domain.copy.CopyStatus;
import com.sladamos.book.domain.details.Authorship;
import com.sladamos.book.domain.details.Binding;
import com.sladamos.book.domain.reading.ReadingStatus;
import com.sladamos.book.domain.series.SeriesSlot;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record BackedUpBookDocument(
        UUID id,
        String title,
        Authorship authorship,
        List<String> authors,
        List<String> genres,
        String isbn,
        String description,
        String publisher,
        Integer publicationYear,
        LocalDate publicationDate,
        Binding binding,
        String language,
        Integer pageCount,
        Boolean filmCover,
        Integer rating,
        boolean favorite,
        String coverColor,
        UUID seriesId,
        SeriesSlot seriesSlot,
        Integer seriesPart,
        Integer seriesOrder,
        Integer volumeNumber,
        Integer volumeCount,
        CopyStatus copyStatus,
        String copyPerson,
        LocalDate copySince,
        ReadingStatus readingStatus,
        LocalDate readOn,
        Instant trashedAt,
        String coverFile) {}
