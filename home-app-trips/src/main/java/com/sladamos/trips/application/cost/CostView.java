package com.sladamos.trips.application.cost;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(
        name = "TripsCostView",
        requiredProperties = {"id", "name", "amount", "currency", "rate", "grosze", "version"})
public record CostView(
        UUID id,
        String name,
        long amount,
        String currency,
        BigDecimal rate,
        LocalDate rateOn,
        long grosze,
        String paidBy,
        int version) {}
