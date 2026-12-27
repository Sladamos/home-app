package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.Optional;

public record TrackPoint(double latitude, double longitude, Optional<Double> elevation) {

    private static final double LOWEST = -500;
    private static final double HIGHEST = 9000;
    private static final double EARTH_RADIUS_METRES = 6_371_000;

    public TrackPoint {
        elevation = elevation == null ? Optional.empty() : elevation;
        if (!Double.isFinite(latitude)
                || !Double.isFinite(longitude)
                || Math.abs(latitude) > 90
                || Math.abs(longitude) > 180
                || elevation
                        .filter(height -> !Double.isFinite(height) || height < LOWEST || height > HIGHEST)
                        .isPresent()) {
            throw new InvalidSportValueException("sport.validation.trackPoint");
        }
    }

    public TrackPoint atHeight(Optional<Double> height) {
        return new TrackPoint(latitude, longitude, height);
    }

    public double metresTo(TrackPoint other) {
        double radians = Math.PI / 180;
        double latitudeChange = (other.latitude - latitude) * radians;
        double longitudeChange = (other.longitude - longitude) * radians;
        double haversine = Math.pow(Math.sin(latitudeChange / 2), 2)
                + Math.cos(latitude * radians)
                        * Math.cos(other.latitude * radians)
                        * Math.pow(Math.sin(longitudeChange / 2), 2);
        return 2 * EARTH_RADIUS_METRES * Math.asin(Math.sqrt(haversine));
    }
}
