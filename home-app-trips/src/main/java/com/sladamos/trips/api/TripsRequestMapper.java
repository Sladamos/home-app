package com.sladamos.trips.api;

import com.sladamos.trips.api.request.PatchCostRequest;
import com.sladamos.trips.api.request.PatchPlaceMarksRequest;
import com.sladamos.trips.api.request.PatchPlaceRequest;
import com.sladamos.trips.api.request.PatchStayRequest;
import com.sladamos.trips.api.request.PatchTripRequest;
import com.sladamos.trips.api.request.PutCostRequest;
import com.sladamos.trips.api.request.PutPlaceRequest;
import com.sladamos.trips.api.request.PutPlaceSpotRequest;
import com.sladamos.trips.api.request.PutStayRequest;
import com.sladamos.trips.api.request.PutTripRequest;
import com.sladamos.trips.api.request.TripDatesRequest;
import com.sladamos.trips.application.cost.ChangeCostCommand;
import com.sladamos.trips.application.cost.CostChanges;
import com.sladamos.trips.application.cost.CostEntry;
import com.sladamos.trips.application.cost.CostMoneyChanges;
import com.sladamos.trips.application.cost.PutCostCommand;
import com.sladamos.trips.application.place.ChangePlaceCommand;
import com.sladamos.trips.application.place.MarkPlaceCommand;
import com.sladamos.trips.application.place.MovePlaceCommand;
import com.sladamos.trips.application.place.PlaceChanges;
import com.sladamos.trips.application.place.PlaceMarks;
import com.sladamos.trips.application.place.PlaceMove;
import com.sladamos.trips.application.place.PutPlaceCommand;
import com.sladamos.trips.application.stay.ChangeStayCommand;
import com.sladamos.trips.application.stay.PutStayCommand;
import com.sladamos.trips.application.stay.StayChanges;
import com.sladamos.trips.application.stay.StayTextChanges;
import com.sladamos.trips.application.trip.ChangeTripCommand;
import com.sladamos.trips.application.trip.PutTripCommand;
import com.sladamos.trips.application.trip.TripChanges;
import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.cost.CostDetails;
import com.sladamos.trips.domain.cost.CostId;
import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.cost.Money;
import com.sladamos.trips.domain.exception.InvalidTripsValueException;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.place.PlaceDetails;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.PlaceSpot;
import com.sladamos.trips.domain.stay.StayAddress;
import com.sladamos.trips.domain.stay.StayDetails;
import com.sladamos.trips.domain.stay.StayId;
import com.sladamos.trips.domain.stay.StayPrice;
import com.sladamos.trips.domain.trip.TripDates;
import com.sladamos.trips.domain.trip.TripDetails;
import com.sladamos.trips.domain.trip.TripId;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class TripsRequestMapper {

    public PutTripCommand putTripCommand(TripId id, PutTripRequest request) {
        TripDates dates = new TripDates(Optional.ofNullable(request.startsOn()), Optional.ofNullable(request.endsOn()));
        TripDetails details = new TripDetails(new TripText(request.place()), dates, new TripText(request.note()));
        return new PutTripCommand(id, details);
    }

    public ChangeTripCommand changeTripCommand(TripId id, PatchTripRequest request) {
        Optional<TripDates> dates = Optional.ofNullable(request.dates()).map(this::datesOf);
        TripChanges changes = new TripChanges(
                versionOf(request.version()),
                Optional.ofNullable(request.place()),
                dates,
                Optional.ofNullable(request.note()));
        return new ChangeTripCommand(id, changes);
    }

    public PutPlaceCommand putPlaceCommand(PlaceId id, PutPlaceRequest request) {
        PlaceDetails details = new PlaceDetails(
                new TripText(request.name()),
                Optional.ofNullable(request.time()),
                new TripText(request.note()),
                new TripLink(request.link()));
        PlaceSpot spot = new PlaceSpot(Optional.ofNullable(request.day()), sortKeyOf(request.sortKey()));
        return new PutPlaceCommand(id, tripIdOf(request.tripId()), details, spot);
    }

    public ChangePlaceCommand changePlaceCommand(PlaceId id, PatchPlaceRequest request) {
        Optional<Optional<LocalTime>> time = Optional.ofNullable(request.time()).map(this::timeOf);
        PlaceChanges changes = new PlaceChanges(
                versionOf(request.version()),
                Optional.ofNullable(request.name()),
                time,
                Optional.ofNullable(request.note()),
                Optional.ofNullable(request.link()));
        return new ChangePlaceCommand(id, changes);
    }

    public MovePlaceCommand movePlaceCommand(PlaceId id, PutPlaceSpotRequest request) {
        PlaceSpot spot = new PlaceSpot(Optional.ofNullable(request.day()), sortKeyOf(request.sortKey()));
        return new MovePlaceCommand(id, new PlaceMove(versionOf(request.version()), spot));
    }

    public MarkPlaceCommand markPlaceCommand(PlaceId id, PatchPlaceMarksRequest request) {
        PlaceMarks marks = new PlaceMarks(Optional.ofNullable(request.wants()), Optional.ofNullable(request.been()));
        return new MarkPlaceCommand(id, marks);
    }

    public PutStayCommand putStayCommand(StayId id, PutStayRequest request) {
        TripDates dates = new TripDates(Optional.ofNullable(request.startsOn()), Optional.ofNullable(request.endsOn()));
        StayAddress address = new StayAddress(new TripText(request.address()), new TripLink(request.link()));
        StayDetails details = new StayDetails(
                new TripText(request.name()),
                dates,
                Optional.ofNullable(request.checkIn()),
                Optional.ofNullable(request.priceGrosze()).map(StayPrice::new),
                Boolean.TRUE.equals(request.booked()),
                address,
                new TripText(request.note()));
        return new PutStayCommand(id, tripIdOf(request.tripId()), details);
    }

    public ChangeStayCommand changeStayCommand(StayId id, PatchStayRequest request) {
        Optional<TripDates> dates = Optional.ofNullable(request.dates()).map(this::datesOf);
        Optional<Optional<StayPrice>> price = Optional.ofNullable(request.price())
                .map(given -> Optional.ofNullable(given.grosze()).map(StayPrice::new));
        StayTextChanges texts = new StayTextChanges(
                Optional.ofNullable(request.address()),
                Optional.ofNullable(request.link()),
                Optional.ofNullable(request.note()));
        StayChanges changes = new StayChanges(
                versionOf(request.version()),
                Optional.ofNullable(request.name()),
                dates,
                Optional.ofNullable(request.checkIn()).map(this::timeOf),
                price,
                Optional.ofNullable(request.booked()),
                texts);
        return new ChangeStayCommand(id, changes);
    }

    public PutCostCommand putCostCommand(CostId id, PutCostRequest request) {
        if (request.amount() == null) {
            throw new InvalidTripsValueException("trips.validation.amount");
        }
        Money money = new Money(request.amount(), new CurrencyCode(request.currency()));
        CostDetails details = new CostDetails(new TripText(request.name()), money, payerOf(request.paidBy()));
        CostEntry entry = new CostEntry(details, rateOf(request.rate()));
        return new PutCostCommand(id, tripIdOf(request.tripId()), entry);
    }

    public ChangeCostCommand changeCostCommand(CostId id, PatchCostRequest request) {
        CostMoneyChanges money = new CostMoneyChanges(
                Optional.ofNullable(request.amount()),
                Optional.ofNullable(request.currency()).map(CurrencyCode::new));
        CostChanges changes = new CostChanges(
                versionOf(request.version()),
                Optional.ofNullable(request.name()),
                money,
                rateOf(request.rate()),
                Optional.ofNullable(request.paidBy()).map(this::payerOf));
        return new ChangeCostCommand(id, changes);
    }

    private TripDates datesOf(TripDatesRequest request) {
        return new TripDates(Optional.ofNullable(request.startsOn()), Optional.ofNullable(request.endsOn()));
    }

    private Optional<PersonId> payerOf(String paidBy) {
        return Optional.ofNullable(paidBy).filter(given -> !given.isBlank()).map(PersonId::new);
    }

    private Optional<ExchangeRate> rateOf(BigDecimal rate) {
        return Optional.ofNullable(rate).map(given -> new ExchangeRate(given, Optional.empty()));
    }

    private TripId tripIdOf(UUID tripId) {
        if (tripId == null) {
            throw new InvalidTripsValueException("trips.validation.trip");
        }
        return new TripId(tripId);
    }

    private Version versionOf(Integer version) {
        if (version == null) {
            throw new InvalidTripsValueException("trips.validation.version");
        }
        return new Version(version);
    }

    private double sortKeyOf(Double sortKey) {
        if (sortKey == null) {
            throw new InvalidTripsValueException("trips.validation.position");
        }
        return sortKey;
    }

    private Optional<LocalTime> timeOf(String time) {
        if (time.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(LocalTime.parse(time.strip()));
        } catch (DateTimeParseException exception) {
            throw new InvalidTripsValueException("trips.validation.time");
        }
    }
}
