package com.sladamos.book.domain.series;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Map;

public record SeriesPosition(SeriesSlot slot, Integer part) {

    public static final int MAX_PART = 999;

    private static final long AT_END = Long.MAX_VALUE - 1;

    private static final long UNNUMBERED = Long.MAX_VALUE;

    public SeriesPosition {
        if (slot == null) {
            throw new InvalidValueException("book.validation.seriesPosition");
        }
        boolean partGiven = part != null;
        if (slot.numbered() != partGiven) {
            throw new InvalidValueException("book.validation.seriesPosition");
        }
        if (partGiven && (part < 1 || part > MAX_PART)) {
            throw new InvalidValueException("book.validation.seriesPosition");
        }
    }

    public SeriesPosition(SeriesSlot slot) {
        this(slot, null);
    }

    public long orderKey() {
        return switch (slot) {
            case EXTRA_BEFORE_FIRST -> 0;
            case PART -> 2L * part;
            case EXTRA_AFTER_PART -> 2L * part + 1;
            case EXTRA_AT_END -> AT_END;
            case UNNUMBERED -> UNNUMBERED;
        };
    }

    public SeriesPosition renumbered(Map<Integer, Integer> newParts) {
        if (!slot.numbered()) {
            return this;
        }
        return new SeriesPosition(slot, newParts.getOrDefault(part, part));
    }
}
