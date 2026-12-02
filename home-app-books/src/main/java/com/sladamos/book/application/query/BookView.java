package com.sladamos.book.application.query;

import java.util.UUID;

public record BookView(
        UUID id,
        String title,
        AuthorsView authors,
        DetailsView details,
        CopyView copy,
        ReadingView reading,
        UUID coverId,
        TrashView trash,
        RecordTimes times) {}
