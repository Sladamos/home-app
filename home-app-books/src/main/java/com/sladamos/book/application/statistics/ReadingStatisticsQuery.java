package com.sladamos.book.application.statistics;

import java.time.Year;
import java.util.Optional;

public record ReadingStatisticsQuery(Optional<Year> year) {}
