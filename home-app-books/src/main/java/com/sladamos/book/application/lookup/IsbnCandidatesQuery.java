package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Title;

public record IsbnCandidatesQuery(Title title, String author, String publisher, Integer year) {}
