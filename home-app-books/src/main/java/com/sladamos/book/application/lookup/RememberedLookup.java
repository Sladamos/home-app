package com.sladamos.book.application.lookup;

import java.time.Instant;
import java.util.Map;

public record RememberedLookup(BookLookup lookup, Map<String, FoundCover> covers, Instant until) {

    public RememberedLookup {
        covers = Map.copyOf(covers);
    }
}
