package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.UUID;

/** Without a rate the bank's rate of today is used. */
@Schema(
        name = "PutTripCostRequest",
        requiredProperties = {"tripId", "name", "amount", "currency"})
public record PutCostRequest(UUID tripId, String name, Long amount, String currency, BigDecimal rate, String paidBy) {}
