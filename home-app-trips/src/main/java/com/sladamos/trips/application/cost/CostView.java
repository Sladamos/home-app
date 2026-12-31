package com.sladamos.trips.application.cost;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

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
