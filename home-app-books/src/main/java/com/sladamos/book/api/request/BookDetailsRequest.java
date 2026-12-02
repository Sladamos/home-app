package com.sladamos.book.api.request;

import java.util.List;

public record BookDetailsRequest(
        List<String> genres,
        String description,
        Integer rating,
        Boolean favorite,
        String coverColor,
        BookEditionRequest edition,
        BookSeriesRequest series) {}
