package com.sladamos.trips.application.trip;

import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.domain.cost.Cost;
import com.sladamos.trips.domain.cost.CostRepository;
import com.sladamos.trips.domain.cost.Settlement;
import com.sladamos.trips.domain.cost.TripCosts;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.person.Person;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.person.PersonRepository;
import com.sladamos.trips.domain.place.Place;
import com.sladamos.trips.domain.place.PlaceRepository;
import com.sladamos.trips.domain.place.Wish;
import com.sladamos.trips.domain.stay.Stay;
import com.sladamos.trips.domain.stay.StayRepository;
import com.sladamos.trips.domain.trip.Trip;
import com.sladamos.trips.domain.trip.TripId;
import com.sladamos.trips.domain.trip.TripRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional(readOnly = true)
public class TripQueryService {

    private final TripRepository tripRepository;
    private final TripParts tripParts;
    private final PersonRepository personRepository;
    private final TripViewMapper tripViewMapper;
    private final TripsChanges tripsChanges;

    public TripQueryService(
            TripRepository tripRepository,
            TripParts tripParts,
            PersonRepository personRepository,
            TripViewMapper tripViewMapper,
            TripsChanges tripsChanges) {
        this.tripRepository = tripRepository;
        this.tripParts = tripParts;
        this.personRepository = personRepository;
        this.tripViewMapper = tripViewMapper;
        this.tripsChanges = tripsChanges;
    }

    public List<TripSummaryView> trips() {
        LocalDate today = tripsChanges.today();
        List<Trip> trips = tripRepository.all();
        Map<TripId, Integer> placeCounts = tripParts.placeRepository().countsByTrip();
        List<Cost> costs = tripParts.costRepository().ofLiveTrips();
        Map<TripId, Long> totals =
                costs.stream().collect(Collectors.groupingBy(Cost::tripId, Collectors.summingLong(Cost::grosze)));
        return trips.stream()
                .map(trip -> tripViewMapper.summaryOf(
                        trip,
                        new TripCounts(
                                placeCounts.getOrDefault(trip.id(), 0), totals.getOrDefault(trip.id(), 0L), today)))
                .sorted(Comparator.comparing(TripSummaryView::startsOn, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(TripSummaryView::place, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public TripView trip(TripId id) {
        Trip trip = tripRepository.find(id).orElseThrow(() -> new TripsNotFoundException("trips.notFound"));
        PlaceRepository placeRepository = tripParts.placeRepository();
        StayRepository stayRepository = tripParts.stayRepository();
        CostRepository costRepository = tripParts.costRepository();
        List<Place> places = placeRepository.ofTrip(id);
        List<Wish> wishes = placeRepository.wishesOf(id);
        List<Stay> stays = stayRepository.ofTrip(id);
        List<Cost> costs = costRepository.ofTrip(id);
        List<Person> people = personRepository.all();
        List<PersonId> activeIds =
                people.stream().filter(Person::active).map(Person::id).toList();
        Settlement settlement = new TripCosts(costs).settle(activeIds);
        TripContents contents = new TripContents(places, wishes, stays, costs, settlement);
        return tripViewMapper.viewOf(trip, new DatedContents(contents, tripsChanges.today()));
    }
}
