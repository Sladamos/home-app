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

    public FoundEdition retitled(String newTitle) {
        return new FoundEdition(
                newTitle,
                volume,
                authors,
                publisher,
                publicationYear,
                publicationDate,
                pageCount,
                language,
                binding,
                series,
                genres,
                description,
                coverLink);
    }

    public FoundEdition partOf(FoundSeries newSeries, String newTitle) {
        return new FoundEdition(
                newTitle,
                null,
                authors,
                publisher,
                publicationYear,
                publicationDate,
                pageCount,
                language,
                binding,
                newSeries,
                genres,
                description,
                coverLink);
    }
}
