package com.sladamos.trips.application.cost;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;

@Schema(
        name = "TripsRateView",
        requiredProperties = {"currency", "rate"})
public record RateView(String currency, BigDecimal rate, LocalDate on) {}
