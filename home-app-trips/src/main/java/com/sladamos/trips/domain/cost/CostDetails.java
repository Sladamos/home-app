package com.sladamos.trips.domain.cost;

import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.person.PersonId;
import java.util.Optional;

public record CostDetails(TripText name, Money money, Optional<PersonId> paidBy) {

    private static final int LONGEST_NAME = 120;

    public CostDetails {
        name = name.required("trips.validation.name").atMost(LONGEST_NAME);
    }
}
