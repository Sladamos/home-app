package com.sladamos.flat.api.request;

import java.math.BigDecimal;

public record FlatFactsRequest(BigDecimal size, Integer rooms, Integer floor, Integer commuteMinutes) {}
