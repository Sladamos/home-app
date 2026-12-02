package com.sladamos.book.api.request;

import com.sladamos.book.domain.details.Authorship;
import java.util.List;

public record PutBookRequest(
        String title,
        Authorship authorship,
        List<String> authors,
        BookDetailsRequest details,
        BookCopyRequest copy,
        BookReadingRequest reading) {}
