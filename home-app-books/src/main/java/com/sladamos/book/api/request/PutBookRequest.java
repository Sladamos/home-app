package com.sladamos.book.api.request;

import java.util.List;

public record PutBookRequest(
        String title, List<String> authors, DetailsRequest details, CopyRequest copy, ReadingRequest reading) {}
