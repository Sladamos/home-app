package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.trail.TrackPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

@Component
public class ValhallaShapes {

    private static final double PRECISION = 1e6;
    private static final int CHARACTER_OFFSET = 63;
    private static final int CHUNK_BITS = 5;
    private static final int CHUNK_MASK = 0x1f;
    private static final int MORE_CHUNKS = 0x20;

    public List<TrackPoint> pointsOfLeg(JsonNode leg) {
        List<TrackPoint> points = pointsOf(leg.path("shape").asString(""));
        JsonNode heights = leg.path("elevation");
        double interval = leg.path("elevation_interval").asDouble(0);
        if (!heights.isArray() || heights.isEmpty() || interval <= 0) {
            return points;
        }
        List<TrackPoint> withHeights = new ArrayList<>();
        double walked = 0;
        for (int index = 0; index < points.size(); index++) {
            TrackPoint point = points.get(index);
            walked += index == 0 ? 0 : points.get(index - 1).metresTo(point);
            withHeights.add(point.atHeight(heightAt(heights, walked / interval)));
        }
        return withHeights;
    }

    public List<TrackPoint> pointsOf(String shape) {
        List<TrackPoint> points = new ArrayList<>();
        int[] position = {0};
        long latitude = 0;
        long longitude = 0;
        while (position[0] < shape.length()) {
            latitude += nextValue(shape, position);
            longitude += nextValue(shape, position);
            points.add(new TrackPoint(latitude / PRECISION, longitude / PRECISION, Optional.empty()));
        }
        return points;
    }

    private Optional<Double> heightAt(JsonNode heights, double step) {
        int last = heights.size() - 1;
        int before = Math.min((int) Math.floor(step), last);
        int after = Math.min(before + 1, last);
        JsonNode lower = heights.path(before);
        JsonNode upper = heights.path(after);
        if (!lower.isNumber() || !upper.isNumber()) {
            return lower.isNumber() ? Optional.of(lower.asDouble()) : Optional.empty();
        }
        double share = Math.min(step - before, 1);
        return Optional.of(lower.asDouble() + (upper.asDouble() - lower.asDouble()) * share);
    }

    private long nextValue(String shape, int[] position) {
        long result = 0;
        int shift = 0;
        int chunk;
        do {
            chunk = shape.charAt(position[0]) - CHARACTER_OFFSET;
            position[0]++;
            result |= (long) (chunk & CHUNK_MASK) << shift;
            shift += CHUNK_BITS;
        } while (chunk >= MORE_CHUNKS);
        return (result & 1) == 1 ? ~(result >> 1) : result >> 1;
    }
}
