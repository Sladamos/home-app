package com.sladamos.book.domain.details;

import java.util.Set;

public record BookDetails(
        Set<Genre> genres,
        Isbn isbn,
        Description description,
        Publisher publisher,
        PageCount pageCount,
        Rating rating,
        boolean favorite,
        CoverColor coverColor) {}
