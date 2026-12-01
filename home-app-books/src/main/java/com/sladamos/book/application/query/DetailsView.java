package com.sladamos.book.application.query;

import java.util.List;

public record DetailsView(
        List<String> genres,
        String isbn,
        String description,
        String publisher,
        Integer pageCount,
        Integer rating,
        boolean favorite,
        String coverColor) {}
