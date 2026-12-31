package com.sladamos.trips.application.cost;

import com.sladamos.trips.domain.cost.CurrencyCode;
import java.util.Optional;

public record CostMoneyChanges(Optional<Long> amount, Optional<CurrencyCode> currency) {}
