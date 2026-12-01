package com.sladamos.book.api.request;

import java.util.List;

public record BookDetailsRequest(
        List<String> genres,
        String isbn,
        String description,
        String publisher,
        Integer pageCount,
        Integer rating,
        Boolean favorite,
        String coverColor) {}
