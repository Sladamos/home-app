package com.sladamos.book.api.request;

import java.math.BigDecimal;
import java.util.UUID;

public record GenreReadingFactorRequest(UUID genreId, BigDecimal factor) {}
