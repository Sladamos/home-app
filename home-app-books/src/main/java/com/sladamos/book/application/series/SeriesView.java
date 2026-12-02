package com.sladamos.book.application.series;

import java.util.List;
import java.util.UUID;

public record SeriesView(UUID id, String name, List<String> mainGenres, int books) {}
