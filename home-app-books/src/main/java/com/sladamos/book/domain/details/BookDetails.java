package com.sladamos.book.domain.details;

import java.util.Set;

public record BookDetails(
        Set<Genre> genres,
        Description description,
        Rating rating,
        boolean favorite,
        CoverColors coverColors,
        Edition edition) {}
