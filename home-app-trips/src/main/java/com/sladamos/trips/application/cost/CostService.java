package com.sladamos.trips.application.cost;

import com.sladamos.trips.application.PutOutcome;
import com.sladamos.trips.application.TripsChanges;
import com.sladamos.trips.application.TripsTransactional;
import com.sladamos.trips.application.trip.TripService;
import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.cost.Cost;
import com.sladamos.trips.domain.cost.CostDetails;
import com.sladamos.trips.domain.cost.CostRepository;
import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.cost.ExchangeRates;
import com.sladamos.trips.domain.cost.Money;
import com.sladamos.trips.domain.exception.TripsConflictException;
import com.sladamos.trips.domain.exception.TripsNotFoundException;
import com.sladamos.trips.domain.trip.TripId;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
@TripsTransactional
public class CostService {

    private final CostRepository costRepository;
    private final TripService tripService;
    private final TripsChanges tripsChanges;
    private final ExchangeRates exchangeRates;

    public CostService(
            CostRepository costRepository,
            TripService tripService,
            TripsChanges tripsChanges,
            ExchangeRates exchangeRates) {
        this.costRepository = costRepository;
        this.tripService = tripService;
        this.tripsChanges = tripsChanges;
        this.exchangeRates = exchangeRates;
    }

    public PutOutcome put(PutCostCommand command) {
        Optional<Cost> existing = costRepository.find(command.id());
        if (existing.isPresent()) {
            return PutOutcome.UNCHANGED;
        }
        tripService.existing(command.tripId());
        ExchangeRate rate = rateFor(command.entry());
        Cost cost = new Cost(command.id(), command.tripId(), command.entry().details(), rate, Version.FIRST);
        Change<Cost> change = tripsChanges.of(cost);
        costRepository.insert(change);
        return PutOutcome.CREATED;
    }

    public TripId change(ChangeCostCommand command) {
        Cost cost = costRepository.find(command.id()).orElseThrow(() -> new TripsNotFoundException("trips.notFound"));
        CostChanges changes = command.changes();
        cost.version().mustMatch(changes.version());
        CostDetails before = cost.details();
        Money beforeMoney = before.money();
        CostMoneyChanges moneyChanges = changes.money();
        Money money = new Money(
                moneyChanges.amount().orElse(beforeMoney.hundredths()),
                moneyChanges.currency().orElse(beforeMoney.currency()));
        CostDetails details = new CostDetails(
                changes.name().map(TripText::new).orElse(before.name()),
                money,
                changes.paidBy().orElse(before.paidBy()));
        boolean sameCurrency = beforeMoney.currency().equals(money.currency());
        ExchangeRate rate = changes.rate().isEmpty() && sameCurrency
                ? cost.rate()
                : rateFor(new CostEntry(details, changes.rate()));
        Cost changed =
                new Cost(cost.id(), cost.tripId(), details, rate, cost.version().next());
        Change<Cost> change = tripsChanges.of(changed);
        if (!costRepository.update(change)) {
            throw new TripsConflictException("trips.conflict");
        }
        return cost.tripId();
    }

    private ExchangeRate rateFor(CostEntry entry) {
        CurrencyCode currency = entry.details().money().currency();
        if (currency.isZloty()) {
            return ExchangeRate.ZLOTY;
        }
        return entry.rate().orElseGet(() -> exchangeRates.today(currency));
    }
}
