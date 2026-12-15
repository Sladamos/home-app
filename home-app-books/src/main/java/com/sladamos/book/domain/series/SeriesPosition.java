package com.sladamos.book.domain.series;

import com.sladamos.book.domain.exception.InvalidValueException;
import java.util.Map;

public record SeriesPosition(SeriesSlot slot, Integer part, Integer order) {

    public static final int MAX_PART = 999;

    public static final int MAX_ORDER = 9999;

    private static final long UNNUMBERED = Long.MAX_VALUE;

    private static final long UNNUMBERED_START = UNNUMBERED - MAX_ORDER - 1;

    private static final long AT_END = UNNUMBERED_START - 1;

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
        if (order != null && (slot != SeriesSlot.UNNUMBERED || order < 1 || order > MAX_ORDER)) {
            throw new InvalidValueException("book.validation.seriesPosition");
        }
    }

    public SeriesPosition(SeriesSlot slot, Integer part) {
        this(slot, part, null);
    }

    public SeriesPosition(SeriesSlot slot) {
        this(slot, null, null);
    }

    public long orderKey() {
        return switch (slot) {
            case EXTRA_BEFORE_FIRST -> 0;
            case PART -> 2L * part;
            case EXTRA_AFTER_PART -> 2L * part + 1;
            case EXTRA_AT_END -> AT_END;
            case UNNUMBERED -> order == null ? UNNUMBERED : UNNUMBERED_START + order;
        };
    }

    public SeriesPosition renumbered(Map<Integer, Integer> newParts) {
        if (!slot.numbered()) {
            return this;
        }
        return new SeriesPosition(slot, newParts.getOrDefault(part, part));
    }

    public SeriesPosition inOrder(int newOrder) {
        if (slot != SeriesSlot.UNNUMBERED) {
            return this;
        }
        return new SeriesPosition(slot, null, newOrder);
    }

    public SeriesPosition keepingOrderOf(SeriesPosition previous) {
        if (slot != SeriesSlot.UNNUMBERED || order != null || previous.order() == null) {
            return this;
        }
        return new SeriesPosition(slot, null, previous.order());
    }
}
