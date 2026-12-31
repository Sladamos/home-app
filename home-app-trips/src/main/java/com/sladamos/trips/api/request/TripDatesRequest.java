package com.sladamos.trips.api.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(name = "TripDatesRequest")
public record TripDatesRequest(LocalDate startsOn, LocalDate endsOn) {}
