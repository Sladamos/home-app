package com.sladamos.book.domain.series;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Comparator;
import java.util.Map;
import java.util.Optional;

public record SeriesPlacement(SeriesId series, SeriesPosition position, Volume volume) {

    public static final Comparator<SeriesPlacement> READING_ORDER = Comparator.comparingLong(
                    (SeriesPlacement placement) -> placement.position().orderKey())
            .thenComparingInt(placement -> placement.volumeNumber().orElse(0));

    public SeriesPlacement {
        if (series == null || position == null) {
            throw new InvalidValueException("book.validation.series");
        }
    }

    public SeriesPlacement(SeriesId series, SeriesPosition position) {
        this(series, position, null);
    }

    public boolean isPart() {
        return position.slot() == SeriesSlot.PART;
    }

    public Optional<Integer> volumeNumber() {
        return Optional.ofNullable(volume).map(Volume::number);
    }

    public SeriesPlacement renumbered(Map<Integer, Integer> newParts) {
        return new SeriesPlacement(series, position.renumbered(newParts), volume);
    }

    public SeriesPlacement movedTo(SeriesId otherSeries) {
        return new SeriesPlacement(otherSeries, position, volume);
    }
}
