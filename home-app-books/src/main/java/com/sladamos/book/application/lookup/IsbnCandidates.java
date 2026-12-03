package com.sladamos.book.application.lookup;

import java.util.List;

public record IsbnCandidates(List<SourceResult> sources, List<IsbnCandidate> candidates) {

    public IsbnCandidates {
        sources = List.copyOf(sources);
        candidates = List.copyOf(candidates);
    }
}
