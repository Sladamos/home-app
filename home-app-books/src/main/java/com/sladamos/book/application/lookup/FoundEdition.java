package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Binding;
import java.time.LocalDate;
import java.util.List;

public record FoundEdition(
        String title,
        Integer volume,
        List<String> authors,
        String publisher,
        Integer publicationYear,
        LocalDate publicationDate,
        Integer pageCount,
        String language,
        Binding binding,
        FoundSeries series,
        List<FoundGenre> genres,
        String description,
        String coverLink) {

    public FoundEdition {
        authors = List.copyOf(authors);
        genres = List.copyOf(genres);
    }
}
