package com.sladamos.trips.infrastructure.rates;

import com.sladamos.trips.domain.cost.ExchangeRate;
import java.time.Instant;

public record KeptRate(ExchangeRate rate, Instant askedAt) {}
