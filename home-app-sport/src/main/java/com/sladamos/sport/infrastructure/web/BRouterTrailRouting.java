package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import com.sladamos.sport.domain.trail.TrailKind;
import com.sladamos.sport.domain.trail.TrailRouting;
import java.net.URI;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class BRouterTrailRouting implements TrailRouting {

    private static final String UNAVAILABLE = "sport.routing.unavailable";
    private static final int MOST_WAYPOINTS = 50;

    private final SportWebProperties sportWebProperties;
    private final SportWebClient sportWebClient;

    public BRouterTrailRouting(SportWebProperties sportWebProperties, SportWebClient sportWebClient) {
        this.sportWebProperties = sportWebProperties;
        this.sportWebClient = sportWebClient;
    }

    @Override
    public TrackLine along(TrailKind kind, TrackLine waypoints) {
        if (waypoints.points().size() > MOST_WAYPOINTS) {
            throw new InvalidSportValueException("sport.validation.waypoints");
        }
        URI address = addressOf(kind, waypoints);
        JsonNode answer = sportWebClient.json(address, UNAVAILABLE);
        JsonNode coordinates = answer.path("features").path(0).path("geometry").path("coordinates");
        if (!coordinates.isArray() || coordinates.size() < 2) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        List<TrackPoint> points = coordinates.valueStream().map(this::pointOf).toList();
        return new TrackLine(points);
    }

    private TrackPoint pointOf(JsonNode coordinate) {
        Optional<Double> elevation =
                coordinate.size() > 2 ? Optional.of(coordinate.path(2).asDouble()) : Optional.empty();
        return new TrackPoint(coordinate.path(1).asDouble(), coordinate.path(0).asDouble(), elevation);
    }

    private URI addressOf(TrailKind kind, TrackLine waypoints) {
        String lonlats = waypoints.points().stream()
                .map(point -> String.format(Locale.ROOT, "%.6f,%.6f", point.longitude(), point.latitude()))
                .collect(Collectors.joining("%7C"));
        String profile = kind == TrailKind.HIKE ? sportWebProperties.hikeProfile() : sportWebProperties.rideProfile();
        String query = "?lonlats=" + lonlats + "&profile=" + profile + "&alternativeidx=0&format=geojson";
        return URI.create(sportWebProperties.routingAddress() + query);
    }
}
