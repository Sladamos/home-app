package com.sladamos.book.application.lookup;

import java.util.List;

public record SourceCandidates(SourceResult result, List<FoundIsbnCandidate> candidates) {

    public SourceCandidates {
        candidates = List.copyOf(candidates);
    }
}
