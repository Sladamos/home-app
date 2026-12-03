package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Binding;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FoundEditionBuilder {

    private String title;

    private Integer volume;

    private final List<String> authors = new ArrayList<>();

    private String publisher;

    private Integer publicationYear;

    private LocalDate publicationDate;

    private Integer pageCount;

    private String language;

    private Binding binding;

    private FoundSeries series;

    private final List<FoundGenre> genres = new ArrayList<>();

    private String description;

    private String coverLink;

    public FoundEditionBuilder title(String title) {
        this.title = title;
        return this;
    }

    public FoundEditionBuilder volume(Integer volume) {
        this.volume = volume;
        return this;
    }

    public FoundEditionBuilder author(String author) {
        if (!authors.contains(author)) {
            authors.add(author);
        }
        return this;
    }

    public FoundEditionBuilder publisher(String publisher) {
        this.publisher = publisher;
        return this;
    }

    public FoundEditionBuilder publicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
        return this;
    }

    public FoundEditionBuilder publicationDate(LocalDate publicationDate) {
        this.publicationDate = publicationDate;
        return this;
    }

    public FoundEditionBuilder pageCount(Integer pageCount) {
        this.pageCount = pageCount;
        return this;
    }

    public FoundEditionBuilder language(String language) {
        this.language = language;
        return this;
    }

    public FoundEditionBuilder binding(Binding binding) {
        this.binding = binding;
        return this;
    }

    public FoundEditionBuilder series(FoundSeries series) {
        this.series = series;
        return this;
    }

    public FoundEditionBuilder genre(FoundGenre genre) {
        genres.add(genre);
        return this;
    }

    public FoundEditionBuilder description(String description) {
        this.description = description;
        return this;
    }

    public FoundEditionBuilder coverLink(String coverLink) {
        this.coverLink = coverLink;
        return this;
    }

    public FoundEdition build() {
        return new FoundEdition(
                title,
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
}
