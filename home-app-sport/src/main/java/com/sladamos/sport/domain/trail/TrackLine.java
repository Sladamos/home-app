package com.sladamos.sport.domain.trail;

import com.sladamos.sport.domain.exception.InvalidSportValueException;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public record TrackLine(List<TrackPoint> points) {

    public static final int MOST_KEPT_POINTS = 2000;
    public static final int MOST_POINTS = 200_000;

    public TrackLine {
        points = points == null ? List.of() : List.copyOf(points);
        if (points.size() < 2 || points.size() > MOST_POINTS) {
            throw new InvalidSportValueException("sport.validation.trackPoints");
        }
    }

    public TrackLine simplified() {
        if (points.size() <= MOST_KEPT_POINTS) {
            return this;
        }
        int last = points.size() - 1;
        List<TrackPoint> kept = IntStream.range(0, MOST_KEPT_POINTS)
                .mapToObj(index -> points.get((int) Math.round((double) index * last / (MOST_KEPT_POINTS - 1))))
                .toList();
        return new TrackLine(kept);
    }

    public boolean lacksHeights() {
        return points.stream().anyMatch(point -> point.elevation().isEmpty());
    }

    public TrackMeasures measures() {
        double distance = 0;
        double climb = 0;
        double descent = 0;
        for (int index = 1; index < points.size(); index++) {
            TrackPoint previous = points.get(index - 1);
            TrackPoint current = points.get(index);
            distance += previous.metresTo(current);
            double change = heightChange(previous, current);
            climb += Math.max(change, 0);
            descent += Math.max(-change, 0);
        }
        Optional<Integer> highest = points.stream()
                .flatMap(point -> point.elevation().stream())
                .max(Double::compare)
                .map(height -> (int) Math.round(height));
        return new TrackMeasures(
                (int) Math.round(distance), (int) Math.round(climb), (int) Math.round(descent), highest, bounds());
    }

    private double heightChange(TrackPoint previous, TrackPoint current) {
        if (previous.elevation().isEmpty() || current.elevation().isEmpty()) {
            return 0;
        }
        return current.elevation().get() - previous.elevation().get();
    }

    private TrackBounds bounds() {
        double south = points.stream().mapToDouble(TrackPoint::latitude).min().orElseThrow();
        double north = points.stream().mapToDouble(TrackPoint::latitude).max().orElseThrow();
        double west = points.stream().mapToDouble(TrackPoint::longitude).min().orElseThrow();
        double east = points.stream().mapToDouble(TrackPoint::longitude).max().orElseThrow();
        return new TrackBounds(south, west, north, east);
    }
}
