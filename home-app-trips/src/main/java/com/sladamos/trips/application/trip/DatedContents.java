package com.sladamos.trips.application.trip;

import java.time.LocalDate;

public record DatedContents(TripContents contents, LocalDate today) {}
