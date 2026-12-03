package com.sladamos.book.application.lookup;

import java.util.List;

public record BookLookup(List<SourceResult> sources, EditionProposal proposal) {

    public BookLookup {
        sources = List.copyOf(sources);
    }

    public boolean found() {
        return sources.stream().anyMatch(result -> result.status() == LookupStatus.FOUND);
    }

    public boolean complete() {
        return sources.stream().noneMatch(result -> result.status() == LookupStatus.FAILED);
    }
}
