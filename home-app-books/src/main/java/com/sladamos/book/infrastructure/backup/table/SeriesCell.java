package com.sladamos.book.infrastructure.backup.table;

import com.sladamos.book.domain.series.SeriesSlot;

public record SeriesCell(String name, SeriesSlot slot, Integer part) {}
