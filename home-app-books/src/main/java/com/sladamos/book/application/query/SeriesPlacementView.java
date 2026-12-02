package com.sladamos.book.application.query;

import com.sladamos.book.domain.series.SeriesSlot;
import java.util.UUID;

public record SeriesPlacementView(
        UUID id, String name, SeriesSlot slot, Integer part, Integer volumeNumber, Integer volumeCount) {}
