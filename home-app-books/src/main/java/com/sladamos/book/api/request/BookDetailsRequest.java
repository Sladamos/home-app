package com.sladamos.book.api.request;

import com.sladamos.book.domain.details.CoverColor;
import java.util.List;

public record BookDetailsRequest(
        List<String> genres,
        String description,
        Integer rating,
        Boolean favorite,
        List<CoverColor> coverColors,
        BookEditionRequest edition) {}
