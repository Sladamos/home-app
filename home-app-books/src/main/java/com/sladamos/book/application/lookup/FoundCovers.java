package com.sladamos.book.application.lookup;

import java.util.List;
import java.util.Map;

public record FoundCovers(List<CoverOption> options, Map<String, FoundCover> images) {

    public FoundCovers {
        options = List.copyOf(options);
        images = Map.copyOf(images);
    }
}
