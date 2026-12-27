package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.List;

public record CruiseDetails(
        String name, CruisePeriod period, CruiseBoard board, SailingHours hours, List<Waypoint> waypoints) {

    public static final int LONGEST_NAME = 100;
    public static final int MOST_WAYPOINTS = 200;

    public CruiseDetails {
        name = name == null ? "" : name.strip();
        waypoints = waypoints == null ? List.of() : List.copyOf(waypoints);
        if (name.isEmpty() || name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.cruiseName");
        }
        if (period == null) {
            throw new InvalidSportValueException("sport.validation.cruisePeriod");
        }
        if (board == null) {
            throw new InvalidSportValueException("sport.validation.cruiseRole");
        }
        if (hours == null) {
            throw new InvalidSportValueException("sport.validation.cruiseHours");
        }
        if (waypoints.size() > MOST_WAYPOINTS) {
            throw new InvalidSportValueException("sport.validation.waypoints");
        }
    }
}
