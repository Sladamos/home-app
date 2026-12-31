package com.sladamos.trips.application.cost;

import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.person.PersonId;
import java.util.Optional;

/** An empty optional keeps the old value; a payer present but empty makes the cost planned. */
public record CostChanges(
        Version version,
        Optional<String> name,
        CostMoneyChanges money,
        Optional<ExchangeRate> rate,
        Optional<Optional<PersonId>> paidBy) {}
