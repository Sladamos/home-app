package com.sladamos.book.application.statistics;

import java.util.UUID;

public record AwardView(
        UUID bookId,
        String title,
        String authors,
        UUID coverId,
        String coverColor,
        boolean saved,
        boolean chosenByOwner,
        Integer volumeNumber,
        Integer volumeCount) {}
