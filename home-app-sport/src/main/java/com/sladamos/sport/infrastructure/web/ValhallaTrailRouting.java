package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import com.sladamos.sport.domain.trail.TrailKind;
import com.sladamos.sport.domain.trail.TrailRouting;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class ValhallaTrailRouting implements TrailRouting {

    private static final String UNAVAILABLE = "sport.routing.unavailable";
    private static final int MOST_WAYPOINTS = 50;
    private static final int HARDEST_TRAILS = 6;
    private static final int HEIGHT_STEP_METRES = 20;

    private final SportWebProperties sportWebProperties;
    private final SportWebClient sportWebClient;
    private final ValhallaShapes valhallaShapes;

    public ValhallaTrailRouting(
            SportWebProperties sportWebProperties, SportWebClient sportWebClient, ValhallaShapes valhallaShapes) {
        this.sportWebProperties = sportWebProperties;
        this.sportWebClient = sportWebClient;
        this.valhallaShapes = valhallaShapes;
    }

    @Override
    public TrackLine along(TrailKind kind, TrackLine waypoints) {
        if (waypoints.points().size() > MOST_WAYPOINTS) {
            throw new InvalidSportValueException("sport.validation.waypoints");
        }
        URI address = addressOf(kind, waypoints);
        JsonNode answer = sportWebClient.json(address, UNAVAILABLE);
        List<TrackPoint> points = new ArrayList<>();
        answer.path("trip").path("legs").valueStream().forEach(leg -> addLeg(points, leg));
        if (points.size() < 2) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        return new TrackLine(points);
    }

    private void addLeg(List<TrackPoint> points, JsonNode leg) {
        List<TrackPoint> legPoints = valhallaShapes.pointsOfLeg(leg);
        boolean continues =
                !points.isEmpty() && !legPoints.isEmpty() && points.getLast().equals(legPoints.getFirst());
        points.addAll(continues ? legPoints.subList(1, legPoints.size()) : legPoints);
    }

    private URI addressOf(TrailKind kind, TrackLine waypoints) {
        String locations = waypoints.points().stream()
                .map(point ->
                        String.format(Locale.ROOT, "{\"lat\":%.6f,\"lon\":%.6f}", point.latitude(), point.longitude()))
                .collect(Collectors.joining(","));
        String costing = kind == TrailKind.HIKE ? sportWebProperties.hikeProfile() : sportWebProperties.rideProfile();
        String question = "{\"locations\":[" + locations + "],\"costing\":\"" + costing
                + "\",\"costing_options\":{\"pedestrian\":{\"max_hiking_difficulty\":" + HARDEST_TRAILS
                + "}},\"directions_type\":\"none\",\"elevation_interval\":" + HEIGHT_STEP_METRES + "}";
        String encoded = URLEncoder.encode(question, StandardCharsets.UTF_8);
        return URI.create(sportWebProperties.routingAddress() + "?json=" + encoded);
    }
}
