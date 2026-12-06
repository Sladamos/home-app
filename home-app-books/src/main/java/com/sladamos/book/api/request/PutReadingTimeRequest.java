package com.sladamos.book.api.request;

import java.util.List;

public record PutReadingTimeRequest(String pace, List<GenreReadingFactorRequest> genres) {}
