package com.sladamos.book.application.lookup;

import java.util.List;

public interface IsbnCandidateSource {

    LookupSource source();

    List<FoundIsbnCandidate> candidatesFor(IsbnCandidatesQuery query);
}
