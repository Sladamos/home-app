package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;

/** The dates and the price are sent whole; a check-in of {@code ""} clears it. */
@Schema(
        name = "PatchTripStayRequest",
        requiredProperties = {"version"})
public record PatchStayRequest(
        Integer version,
        String name,
        TripDatesRequest dates,
        String checkIn,
        StayPriceRequest price,
        Boolean booked,
        String address,
        String link,
        String note) {}
