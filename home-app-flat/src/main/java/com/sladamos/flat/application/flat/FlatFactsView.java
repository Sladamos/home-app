package com.sladamos.flat.application.flat;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record FlatFactsView(BigDecimal size, Integer rooms, Integer floor, Integer commuteMinutes) {}
