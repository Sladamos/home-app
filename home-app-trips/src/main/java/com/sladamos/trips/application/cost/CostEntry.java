package com.sladamos.trips.application.cost;

import com.sladamos.trips.domain.cost.CostDetails;
import com.sladamos.trips.domain.cost.ExchangeRate;
import java.util.Optional;

/** What the form gives: the cost and, when the person typed it, the rate. */
public record CostEntry(CostDetails details, Optional<ExchangeRate> rate) {}
