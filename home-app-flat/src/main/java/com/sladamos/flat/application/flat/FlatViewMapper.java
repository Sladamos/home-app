package com.sladamos.flat.application.flat;

import com.sladamos.flat.application.sharing.FlatConnection;
import com.sladamos.flat.domain.flat.Flat;
import com.sladamos.flat.domain.flat.FlatCosts;
import com.sladamos.flat.domain.flat.FlatDetails;
import com.sladamos.flat.domain.flat.FlatFacts;
import com.sladamos.flat.domain.flat.FlatFeatures;
import com.sladamos.flat.domain.flat.FlatImpressions;
import com.sladamos.flat.domain.flat.FlatState;
import com.sladamos.flat.domain.person.Person;
import com.sladamos.flat.domain.rating.Rating;
import com.sladamos.flat.domain.visit.VisitAnswer;
import com.sladamos.flat.domain.visit.VisitCheck;
import com.sladamos.flat.domain.visit.VisitQuestion;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import org.springframework.stereotype.Component;

@Component
public class FlatViewMapper {

    private final FlatConnection flatConnection;

    public FlatViewMapper(FlatConnection flatConnection) {
        this.flatConnection = flatConnection;
    }

    public FlatView viewOf(Flat flat, FlatAttachments attachments) {
        FlatDetails details = flat.details();
        FlatFeatures features = flat.features();
        FlatState state = flat.state();
        List<UUID> photoIds =
                attachments.photos().stream().map(photo -> photo.id().value()).toList();
        return new FlatView(
                flat.id().value(),
                details.name().value(),
                details.link().value(),
                details.contact().value(),
                details.notes().value(),
                costsView(flat.costs()),
                factsView(features.facts()),
                features.amenities().stream().sorted().toList(),
                impressionsView(features.impressions()),
                state.status(),
                state.visitAt().orElse(null),
                ratingsView(attachments.ratings()),
                answers(attachments.checks()),
                photoIds,
                !attachments.plannedFlats().isEmpty());
    }

    public TrashedFlatView trashedViewOf(Flat flat) {
        LocalDate trashedOn = flat.state().trashedOn().orElseThrow();
        LocalDate purgedOn = flat.purgedOn().orElseThrow();
        return new TrashedFlatView(flat.id().value(), flat.details().name().value(), trashedOn, purgedOn);
    }

    private FlatCostsView costsView(FlatCosts costs) {
        return new FlatCostsView(
                costs.rent(), costs.administration(), costs.utilities(), costs.deposit(), costs.commission());
    }

    private FlatFactsView factsView(FlatFacts facts) {
        return new FlatFactsView(
                facts.size().orElse(null),
                facts.rooms().orElse(null),
                facts.floor().orElse(null),
                facts.commuteMinutes().orElse(null));
    }

    private FlatImpressionsView impressionsView(FlatImpressions impressions) {
        return new FlatImpressionsView(impressions.bright(), impressions.quiet(), impressions.kitchen());
    }

    private FlatRatingsView ratingsView(List<Rating> ratings) {
        Person me = flatConnection.currentPerson();
        int mine = starsFrom(ratings, person -> person == me);
        int partner = starsFrom(ratings, person -> person != me);
        return new FlatRatingsView(mine, partner);
    }

    private int starsFrom(List<Rating> ratings, Predicate<Person> isAuthor) {
        return ratings.stream()
                .filter(rating -> isAuthor.test(rating.person()))
                .mapToInt(rating -> rating.stars().value())
                .findFirst()
                .orElse(0);
    }

    private Map<VisitQuestion, VisitAnswer> answers(List<VisitCheck> checks) {
        Map<VisitQuestion, VisitAnswer> answers = new EnumMap<>(VisitQuestion.class);
        checks.forEach(check -> answers.put(check.id().question(), check.answer()));
        return answers;
    }
}
