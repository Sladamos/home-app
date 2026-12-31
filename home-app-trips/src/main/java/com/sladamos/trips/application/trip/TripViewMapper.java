package com.sladamos.trips.application.trip;

import com.sladamos.trips.application.cost.CostView;
import com.sladamos.trips.application.cost.PaidView;
import com.sladamos.trips.application.cost.SettlementView;
import com.sladamos.trips.application.place.PlaceMarkView;
import com.sladamos.trips.application.place.PlaceView;
import com.sladamos.trips.application.stay.StayView;
import com.sladamos.trips.domain.cost.Cost;
import com.sladamos.trips.domain.cost.CostDetails;
import com.sladamos.trips.domain.cost.Settlement;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.place.Place;
import com.sladamos.trips.domain.place.PlaceDetails;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.Wish;
import com.sladamos.trips.domain.stay.Stay;
import com.sladamos.trips.domain.stay.StayDetails;
import com.sladamos.trips.domain.stay.StayPrice;
import com.sladamos.trips.domain.trip.Trip;
import com.sladamos.trips.domain.trip.TripDates;
import com.sladamos.trips.domain.trip.TripDetails;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class TripViewMapper {

    private static final Comparator<PlaceView> PLAN_ORDER = Comparator.comparing(
                    PlaceView::day, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(PlaceView::time, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparingDouble(PlaceView::sortKey);

    public TripSummaryView summaryOf(Trip trip, TripCounts counts) {
        TripDetails details = trip.details();
        TripDates dates = details.dates();
        return new TripSummaryView(
                trip.id().value(),
                details.place().value(),
                dates.startsOn().orElse(null),
                dates.endsOn().orElse(null),
                details.note().value(),
                dates.statusOn(counts.today()),
                trip.version().value(),
                counts.places(),
                counts.totalGrosze());
    }

    public TripView viewOf(Trip trip, DatedContents dated) {
        TripDetails details = trip.details();
        TripDates dates = details.dates();
        TripContents contents = dated.contents();
        List<LocalDate> days = dates.days();
        Map<PlaceId, List<Wish>> wishesByPlace =
                contents.wishes().stream().collect(Collectors.groupingBy(Wish::placeId));
        List<PlaceView> places = contents.places().stream()
                .map(place -> placeViewOf(place, new PlaceSurroundings(days, wishesByPlace)))
                .sorted(PLAN_ORDER)
                .toList();
        List<StayView> stays = contents.stays().stream()
                .map(this::stayViewOf)
                .sorted(Comparator.comparing(StayView::startsOn, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        List<CostView> costs = contents.costs().stream().map(this::costViewOf).toList();
        return new TripView(
                trip.id().value(),
                details.place().value(),
                dates.startsOn().orElse(null),
                dates.endsOn().orElse(null),
                details.note().value(),
                dates.statusOn(dated.today()),
                trip.version().value(),
                days,
                places,
                stays,
                costs,
                settlementViewOf(contents.settlement()));
    }

    private PlaceView placeViewOf(Place place, PlaceSurroundings surroundings) {
        PlaceDetails details = place.details();
        LocalDate day = place.spot().day().filter(surroundings.days()::contains).orElse(null);
        LocalTime time = details.time().orElse(null);
        List<PlaceMarkView> marks = surroundings.wishesByPlace().getOrDefault(place.id(), List.of()).stream()
                .filter(wish -> wish.marks().wants() || wish.marks().been())
                .map(wish -> new PlaceMarkView(
                        wish.personId().value(),
                        wish.marks().wants(),
                        wish.marks().been()))
                .sorted(Comparator.comparing(PlaceMarkView::personId))
                .toList();
        return new PlaceView(
                place.id().value(),
                details.name().value(),
                day,
                time,
                details.note().value(),
                details.link().value(),
                place.spot().sortKey(),
                place.version().value(),
                marks);
    }

    private StayView stayViewOf(Stay stay) {
        StayDetails details = stay.details();
        TripDates dates = details.dates();
        return new StayView(
                stay.id().value(),
                details.name().value(),
                dates.startsOn().orElse(null),
                dates.endsOn().orElse(null),
                details.checkIn().orElse(null),
                details.price().map(StayPrice::grosze).orElse(null),
                details.booked(),
                details.address().street().value(),
                details.address().link().value(),
                details.note().value(),
                stay.version().value());
    }

    private CostView costViewOf(Cost cost) {
        CostDetails details = cost.details();
        return new CostView(
                cost.id().value(),
                details.name().value(),
                details.money().hundredths(),
                details.money().currency().value(),
                cost.rate().zloty(),
                cost.rate().on().orElse(null),
                cost.grosze(),
                details.paidBy().map(PersonId::value).orElse(null),
                cost.version().value());
    }

    private SettlementView settlementViewOf(Settlement settlement) {
        List<PaidView> paid = settlement.paid().entrySet().stream()
                .map(entry -> new PaidView(entry.getKey().value(), entry.getValue()))
                .sorted(Comparator.comparingLong(PaidView::grosze).reversed().thenComparing(PaidView::personId))
                .toList();
        long paidTotal = paid.stream().mapToLong(PaidView::grosze).sum();
        return new SettlementView(
                paidTotal + settlement.planned(),
                settlement.planned(),
                paid,
                settlement.leader().map(PersonId::value).orElse(null),
                settlement.lead());
    }
}
