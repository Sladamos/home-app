package com.sladamos.book.application.query;

import java.util.List;

public record DetailsView(
        List<String> genres,
        String description,
        Integer rating,
        boolean favorite,
        String coverColor,
        EditionView edition,
        SeriesPlacementView series) {}
