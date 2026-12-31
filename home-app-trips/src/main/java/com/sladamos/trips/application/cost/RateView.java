package com.sladamos.trips.application.cost;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RateView(String currency, BigDecimal rate, LocalDate on) {}
