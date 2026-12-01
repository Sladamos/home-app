package com.sladamos.book.application.query;

import java.util.List;
import java.util.UUID;

public record BookView(
        UUID id,
        String title,
        List<String> authors,
        DetailsView details,
        CopyView copy,
        ReadingView reading,
        UUID coverId,
        TrashView trash,
        RecordTimes times) {}
