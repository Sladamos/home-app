package com.sladamos.flat.application.flat;

import java.math.BigDecimal;

public record FlatFactsView(BigDecimal size, Integer rooms, Integer floor, Integer commuteMinutes) {}
