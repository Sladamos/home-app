package com.sladamos.book.application.query;

import com.sladamos.book.domain.details.Binding;
import java.time.LocalDate;

public record EditionView(
        String isbn,
        String publisher,
        Integer publicationYear,
        LocalDate publicationDate,
        Binding binding,
        String language,
        Integer pageCount,
        boolean filmCover,
        Integer volumeNumber,
        Integer volumeCount) {}
