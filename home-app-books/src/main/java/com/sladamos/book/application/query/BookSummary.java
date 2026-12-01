package com.sladamos.book.application.query;

import java.util.List;
import java.util.UUID;

public record BookSummary(
        UUID id,
        String title,
        List<String> authors,
        DetailsView details,
        CopyView copy,
        ReadingView reading,
        UUID coverId,
        RecordTimes times) {}
