package com.sladamos.flat.domain.flat;

import java.util.Set;

public record FlatFeatures(FlatFacts facts, Set<FlatAmenity> amenities, FlatImpressions impressions) {

    public FlatFeatures {
        amenities = Set.copyOf(amenities);
    }
}
