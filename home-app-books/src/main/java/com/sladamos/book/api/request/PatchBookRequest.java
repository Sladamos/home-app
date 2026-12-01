package com.sladamos.book.api.request;

import java.util.List;

public record PatchBookRequest(
        String title,
        List<String> authors,
        BookDetailsRequest details,
        BookCopyRequest copy,
        BookReadingRequest reading) {}
