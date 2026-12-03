package com.sladamos.book.application.lookup;

import com.sladamos.book.domain.details.Binding;
import java.time.LocalDate;
import java.util.List;

public record EditionProposal(
        List<String> titles,
        Integer volume,
        List<String> authors,
        List<String> publishers,
        List<Integer> publicationYears,
        LocalDate publicationDate,
        List<Integer> pageCounts,
        String language,
        Binding binding,
        FoundSeries series,
        List<String> genres,
        String description,
        List<CoverOption> covers) {

    public EditionProposal {
        covers = List.copyOf(covers);
    }
}
