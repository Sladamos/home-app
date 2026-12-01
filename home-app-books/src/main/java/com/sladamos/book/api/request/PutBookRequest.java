package com.sladamos.book.api.request;

import java.util.List;

public record PutBookRequest(
        String title,
        List<String> authors,
        BookDetailsRequest details,
        BookCopyRequest copy,
        BookReadingRequest reading) {}
