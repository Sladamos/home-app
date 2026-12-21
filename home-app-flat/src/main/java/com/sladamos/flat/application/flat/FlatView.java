package com.sladamos.flat.application.flat;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.sladamos.flat.domain.flat.FlatAmenity;
import com.sladamos.flat.domain.flat.FlatStatus;
import com.sladamos.flat.domain.visit.VisitAnswer;
import com.sladamos.flat.domain.visit.VisitQuestion;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(
        requiredProperties = {
            "id",
            "name",
            "link",
            "contact",
            "notes",
            "costs",
            "facts",
            "amenities",
            "impressions",
            "status",
            "ratings",
            "checks",
            "photoIds",
            "planned"
        })
public record FlatView(
        UUID id,
        String name,
        String link,
        String contact,
        String notes,
        FlatCostsView costs,
        FlatFactsView facts,
        List<FlatAmenity> amenities,
        FlatImpressionsView impressions,
        FlatStatus status,
        LocalDateTime visitAt,
        FlatRatingsView ratings,
        Map<VisitQuestion, VisitAnswer> checks,
        List<UUID> photoIds,
        boolean planned) {}
