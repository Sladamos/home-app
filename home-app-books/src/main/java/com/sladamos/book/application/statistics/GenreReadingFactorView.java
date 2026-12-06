package com.sladamos.book.application.statistics;

import java.math.BigDecimal;
import java.util.UUID;

public record GenreReadingFactorView(UUID id, String name, BigDecimal factor, BigDecimal defaultFactor) {}
