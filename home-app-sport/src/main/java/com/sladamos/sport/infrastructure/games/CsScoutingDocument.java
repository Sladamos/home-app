package com.sladamos.sport.infrastructure.games;

import java.util.List;

public record CsScoutingDocument(List<String> seeds, List<CsScoutedDocument> scouted) {

    public CsScoutingDocument {
        seeds = seeds == null ? List.of() : List.copyOf(seeds);
        scouted = scouted == null ? List.of() : List.copyOf(scouted);
    }
}
