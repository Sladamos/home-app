package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/** A payer of {@code ""} makes the cost planned; a new currency without a rate takes the bank's rate of today. */
@Schema(
        name = "PatchTripCostRequest",
        requiredProperties = {"version"})
public record PatchCostRequest(
        Integer version, String name, Long amount, String currency, BigDecimal rate, String paidBy) {}
