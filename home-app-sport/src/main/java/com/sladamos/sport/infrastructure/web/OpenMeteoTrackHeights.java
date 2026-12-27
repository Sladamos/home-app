package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.exception.SportServiceUnavailableException;
import com.sladamos.sport.domain.trail.TrackHeights;
import com.sladamos.sport.domain.trail.TrackLine;
import com.sladamos.sport.domain.trail.TrackPoint;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class OpenMeteoTrackHeights implements TrackHeights {

    private static final String UNAVAILABLE = "sport.heights.unavailable";
    private static final int POINTS_PER_QUESTION = 100;

    private final SportWebProperties sportWebProperties;
    private final SportWebClient sportWebClient;

    public OpenMeteoTrackHeights(SportWebProperties sportWebProperties, SportWebClient sportWebClient) {
        this.sportWebProperties = sportWebProperties;
        this.sportWebClient = sportWebClient;
    }

    @Override
    public TrackLine filled(TrackLine line) {
        List<TrackPoint> points = line.points();
        List<TrackPoint> filled = new ArrayList<>();
        for (int start = 0; start < points.size(); start += POINTS_PER_QUESTION) {
            List<TrackPoint> part = points.subList(start, Math.min(start + POINTS_PER_QUESTION, points.size()));
            filled.addAll(filledPart(part));
        }
        return new TrackLine(filled);
    }

    private List<TrackPoint> filledPart(List<TrackPoint> part) {
        URI address = addressOf(part);
        JsonNode answer = sportWebClient.json(address, UNAVAILABLE);
        JsonNode heights = answer.path("elevation");
        if (!heights.isArray() || heights.size() != part.size()) {
            throw new SportServiceUnavailableException(UNAVAILABLE, null);
        }
        List<TrackPoint> filled = new ArrayList<>();
        for (int index = 0; index < part.size(); index++) {
            TrackPoint point = part.get(index);
            JsonNode answered = heights.path(index);
            Optional<Double> height = point.elevation().or(() -> heightOf(answered));
            filled.add(point.atHeight(height));
        }
        return filled;
    }

    private Optional<Double> heightOf(JsonNode height) {
        return height.isNumber() ? Optional.of(height.asDouble()) : Optional.empty();
    }

    private URI addressOf(List<TrackPoint> part) {
        String latitudes = part.stream()
                .map(point -> String.format(Locale.ROOT, "%.6f", point.latitude()))
                .collect(Collectors.joining(","));
        String longitudes = part.stream()
                .map(point -> String.format(Locale.ROOT, "%.6f", point.longitude()))
                .collect(Collectors.joining(","));
        return URI.create(sportWebProperties.heightsAddress() + "?latitude=" + latitudes + "&longitude=" + longitudes);
    }
}
