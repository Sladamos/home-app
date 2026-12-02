package com.sladamos.book.api.request;

import com.sladamos.book.domain.details.Binding;
import java.time.LocalDate;

public record BookEditionRequest(
        String isbn,
        String publisher,
        Integer publicationYear,
        LocalDate publicationDate,
        Binding binding,
        String language,
        Integer pageCount,
        Boolean filmCover,
        Integer volumeNumber,
        Integer volumeCount) {}
