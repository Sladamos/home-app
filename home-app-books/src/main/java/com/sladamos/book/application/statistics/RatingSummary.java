package com.sladamos.book.application.statistics;

import java.math.BigDecimal;
import java.util.List;

public record RatingSummary(BigDecimal average, List<RatingCount> counts) {}
