package com.sladamos.sport.domain.sailing;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record CruiseChanges(
        Optional<String> name,
        Optional<LocalDate> from,
        Optional<LocalDate> to,
        Optional<CruiseBoard> board,
        Optional<SailingHours> hours,
        Optional<List<Waypoint>> waypoints) {

    public CruiseDetails appliedTo(CruiseDetails details) {
        CruisePeriod period = new CruisePeriod(
                from.orElse(details.period().from()), to.orElse(details.period().to()));
        return new CruiseDetails(
                name.orElse(details.name()),
                period,
                board.orElse(details.board()),
                hours.orElse(details.hours()),
                waypoints.orElse(details.waypoints()));
    }
}
