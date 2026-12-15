package com.sladamos.book.domain.series;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Map;

public record SeriesPlacement(SeriesId series, SeriesPosition position) {

    public SeriesPlacement {
        if (series == null || position == null) {
            throw new InvalidValueException("book.validation.series");
        }
    }

    public boolean isPart() {
        return position.slot() == SeriesSlot.PART;
    }

    public SeriesPlacement renumbered(Map<Integer, Integer> newParts) {
        return new SeriesPlacement(series, position.renumbered(newParts));
    }

    public SeriesPlacement inOrder(int order) {
        return new SeriesPlacement(series, position.inOrder(order));
    }

    public SeriesPlacement keepingOrderOf(SeriesPlacement previous) {
        if (previous == null || !previous.series().equals(series)) {
            return this;
        }
        return new SeriesPlacement(series, position.keepingOrderOf(previous.position()));
    }

    public SeriesPlacement movedTo(SeriesId otherSeries) {
        return new SeriesPlacement(otherSeries, position);
    }
}
