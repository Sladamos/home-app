package com.sladamos.trips.application.person;

import com.sladamos.trips.application.TripsSide;

public record SeatView(TripsSide side, String me, String hostName) {}
