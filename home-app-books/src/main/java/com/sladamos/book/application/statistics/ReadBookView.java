package com.sladamos.book.application.statistics;

import java.time.LocalDate;
import java.util.UUID;

public record ReadBookView(
        UUID id,
        String title,
        String authors,
        UUID coverId,
        String coverColor,
        Integer pages,
        Integer rating,
        LocalDate finishedOn,
        long minutes,
        Integer volumeNumber,
        Integer volumeCount) {}
