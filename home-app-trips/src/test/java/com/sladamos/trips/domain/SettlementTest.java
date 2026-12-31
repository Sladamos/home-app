package com.sladamos.trips.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.trips.domain.cost.Cost;
import com.sladamos.trips.domain.cost.CostDetails;
import com.sladamos.trips.domain.cost.CostId;
import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.cost.Money;
import com.sladamos.trips.domain.cost.Settlement;
import com.sladamos.trips.domain.cost.TripCosts;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.trip.TripId;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SettlementTest {

    private static final PersonId ADAM = PersonId.OWNER;

    private static final PersonId OLA = new PersonId("homeapp_guest_0a1b2c3d4e5f");

    private static final PersonId KASIA = new PersonId("homeapp_guest_9f8e7d6c5b4a");

    private static final TripId TRIP = new TripId(UUID.randomUUID());

    @Test
    void sumsWhatEveryonePaidAndSaysWhoPaidMoreAndByHowMuch() {
        List<Cost> costs =
                List.of(cost(39000, Optional.of(ADAM)), cost(21000, Optional.of(OLA)), cost(34000, Optional.of(OLA)));

        Settlement settlement = new TripCosts(costs).settle(List.of(ADAM, OLA));

        assertThat(settlement.paid()).containsEntry(ADAM, 39000L).containsEntry(OLA, 55000L);
        assertThat(settlement.leader()).contains(OLA);
        assertThat(settlement.lead()).isEqualTo(16000);
        assertThat(settlement.planned()).isZero();
    }

    @Test
    void comparesTheTopPayerWithTheNextOneWhenMorePeopleGo() {
        List<Cost> costs = List.of(cost(30000, Optional.of(ADAM)), cost(10000, Optional.of(OLA)));

        Settlement settlement = new TripCosts(costs).settle(List.of(ADAM, OLA, KASIA));

        assertThat(settlement.paid()).containsEntry(KASIA, 0L);
        assertThat(settlement.leader()).contains(ADAM);
        assertThat(settlement.lead()).isEqualTo(20000);
    }

    @Test
    void namesNobodyWhenEveryonePaidTheSame() {
        List<Cost> costs = List.of(cost(10000, Optional.of(ADAM)), cost(10000, Optional.of(OLA)));

        Settlement settlement = new TripCosts(costs).settle(List.of(ADAM, OLA));

        assertThat(settlement.leader()).isEmpty();
        assertThat(settlement.lead()).isZero();
        assertThat(new TripCosts(List.of()).settle(List.of(ADAM, OLA)).leader()).isEmpty();
        assertThat(new TripCosts(List.of()).settle(List.of()).leader()).isEmpty();
    }

    @Test
    void keepsPlannedCostsApartAndCountsPaymentsOfPeopleWhoLeft() {
        List<Cost> costs = List.of(cost(5000, Optional.empty()), cost(7000, Optional.of(KASIA)));

        Settlement settlement = new TripCosts(costs).settle(List.of(ADAM));

        assertThat(settlement.planned()).isEqualTo(5000);
        assertThat(settlement.paid()).containsEntry(KASIA, 7000L).containsEntry(ADAM, 0L);
        assertThat(settlement.leader()).contains(KASIA);
    }

    @Test
    void turnsForeignMoneyIntoGroszeWithTheRateOfTheCostRoundingHalfUp() {
        Money euros = new Money(1, new CurrencyCode("EUR"));
        ExchangeRate rate = new ExchangeRate(new BigDecimal("4.5"), Optional.empty());

        assertThat(rate.groszeOf(euros)).isEqualTo(5);
        assertThat(ExchangeRate.ZLOTY.groszeOf(new Money(12345, CurrencyCode.PLN)))
                .isEqualTo(12345);
    }

    private Cost cost(long grosze, Optional<PersonId> paidBy) {
        CostDetails details = new CostDetails(new TripText("Koszt"), new Money(grosze, CurrencyCode.PLN), paidBy);
        return new Cost(new CostId(UUID.randomUUID()), TRIP, details, ExchangeRate.ZLOTY, Version.FIRST);
    }
}
