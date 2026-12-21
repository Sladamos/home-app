package com.sladamos.flat.api.request;

import com.sladamos.flat.domain.flat.FlatAmenity;
import com.sladamos.flat.domain.flat.FlatStatus;
import java.time.LocalDateTime;
import java.util.Set;

public record PutFlatRequest(
        String name,
        String link,
        String contact,
        String notes,
        FlatCostsRequest costs,
        FlatFactsRequest facts,
        Set<FlatAmenity> amenities,
        FlatImpressionsRequest impressions,
        FlatStatus status,
        LocalDateTime visitAt) {}
