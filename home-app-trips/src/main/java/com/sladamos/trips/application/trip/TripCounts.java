package com.sladamos.trips.application.trip;

import java.time.LocalDate;

public record TripCounts(int places, long totalGrosze, LocalDate today) {}
