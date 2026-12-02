package com.sladamos.book.api.request;

import com.sladamos.book.domain.series.SeriesSlot;
import java.util.UUID;

public record BookSeriesRequest(UUID id, SeriesSlot slot, Integer part, Integer volumeNumber, Integer volumeCount) {}
