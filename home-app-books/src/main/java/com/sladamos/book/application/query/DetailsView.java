package com.sladamos.book.application.query;

import com.sladamos.book.domain.details.CoverColor;
import java.util.List;

public record DetailsView(
        List<String> genres,
        String description,
        Integer rating,
        boolean favorite,
        List<CoverColor> coverColors,
        EditionView edition) {}
