package com.sladamos.sport.infrastructure.web;

import com.sladamos.sport.domain.trail.TrackPoint;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ValhallaShapes {

    private static final double PRECISION = 1e6;
    private static final int CHARACTER_OFFSET = 63;
    private static final int CHUNK_BITS = 5;
    private static final int CHUNK_MASK = 0x1f;
    private static final int MORE_CHUNKS = 0x20;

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
