package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** Sent whole; no grosze clears the price. */
@Schema(name = "TripStayPriceRequest")
public record StayPriceRequest(Long grosze) {}
