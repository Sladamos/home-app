package com.sladamos.sport.domain.sailing;

import com.sladamos.sport.domain.exception.InvalidSportValueException;

public record Waypoint(double latitude, double longitude, String name) {

    public static final int LONGEST_NAME = 60;

    public Waypoint {
        name = name == null ? "" : name.strip();
        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90
                || Math.abs(longitude) > 180) {
            throw new InvalidSportValueException("sport.validation.waypoint");
        }
        if (name.length() > LONGEST_NAME) {
            throw new InvalidSportValueException("sport.validation.waypointName");
        }
    }
}
