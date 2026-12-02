package com.sladamos.book.application.query;

import java.util.UUID;

public record BookSummary(
        UUID id,
        String title,
        AuthorsView authors,
        DetailsView details,
        CopyView copy,
        ReadingView reading,
        UUID coverId,
        RecordTimes times) {}
