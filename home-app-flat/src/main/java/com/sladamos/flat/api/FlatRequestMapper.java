package com.sladamos.flat.api;

import com.sladamos.flat.api.request.FlatCostsRequest;
import com.sladamos.flat.api.request.FlatFactsRequest;
import com.sladamos.flat.api.request.FlatImpressionsRequest;
import com.sladamos.flat.api.request.PatchFlatRequest;
import com.sladamos.flat.api.request.PutFlatRequest;
import com.sladamos.flat.application.flat.ChangeFlatCommand;
import com.sladamos.flat.application.flat.PutFlatCommand;
import com.sladamos.flat.domain.flat.FlatAmenity;
import com.sladamos.flat.domain.flat.FlatContact;
import com.sladamos.flat.domain.flat.FlatCosts;
import com.sladamos.flat.domain.flat.FlatDetails;
import com.sladamos.flat.domain.flat.FlatFacts;
import com.sladamos.flat.domain.flat.FlatFeatures;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatImpressions;
import com.sladamos.flat.domain.flat.FlatLink;
import com.sladamos.flat.domain.flat.FlatName;
import com.sladamos.flat.domain.flat.FlatNotes;
import com.sladamos.flat.domain.flat.FlatStatus;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class FlatRequestMapper {

    private static final FlatFactsRequest NO_FACTS = new FlatFactsRequest(null, null, null, null);

    private static final FlatCostsRequest NO_COSTS = new FlatCostsRequest(null, null, null, null, null);

    private static final FlatImpressionsRequest AVERAGE = new FlatImpressionsRequest(3, 3, 3);

    public PutFlatCommand putFlatCommand(FlatId id, PutFlatRequest request) {
        FlatDetails details = new FlatDetails(
                new FlatName(request.name()),
                new FlatLink(request.link()),
                new FlatContact(request.contact()),
                new FlatNotes(request.notes()));
        FlatCostsRequest costs = Objects.requireNonNullElse(request.costs(), NO_COSTS);
        FlatStatus status = Objects.requireNonNullElse(request.status(), FlatStatus.NEW);
        return new PutFlatCommand(
                id, details, costsOf(costs), featuresOf(request), status, Optional.ofNullable(request.visitAt()));
    }

    public ChangeFlatCommand changeFlatCommand(FlatId id, PatchFlatRequest request) {
        Optional<FlatNotes> notes = Optional.ofNullable(request.notes()).map(FlatNotes::new);
        return new ChangeFlatCommand(id, Optional.ofNullable(request.status()), notes);
    }

    private FlatFeatures featuresOf(PutFlatRequest request) {
        FlatFactsRequest facts = Objects.requireNonNullElse(request.facts(), NO_FACTS);
        Set<FlatAmenity> amenities = Objects.requireNonNullElse(request.amenities(), Set.of());
        FlatImpressionsRequest impressions = Objects.requireNonNullElse(request.impressions(), AVERAGE);
        return new FlatFeatures(
                factsOf(facts),
                amenities,
                new FlatImpressions(impressions.bright(), impressions.quiet(), impressions.kitchen()));
    }

    private FlatFacts factsOf(FlatFactsRequest facts) {
        return new FlatFacts(
                Optional.ofNullable(facts.size()),
                Optional.ofNullable(facts.rooms()),
                Optional.ofNullable(facts.floor()),
                Optional.ofNullable(facts.commuteMinutes()));
    }

    private FlatCosts costsOf(FlatCostsRequest costs) {
        return new FlatCosts(
                Objects.requireNonNullElse(costs.rent(), 0),
                Objects.requireNonNullElse(costs.administration(), 0),
                Objects.requireNonNullElse(costs.utilities(), 0),
                Objects.requireNonNullElse(costs.deposit(), 0),
                Objects.requireNonNullElse(costs.commission(), 0));
    }
}
