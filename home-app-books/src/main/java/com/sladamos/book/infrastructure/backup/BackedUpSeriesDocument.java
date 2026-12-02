package com.sladamos.book.infrastructure.backup;

import java.util.List;
import java.util.UUID;

public record BackedUpSeriesDocument(UUID id, String name, List<String> mainGenres) {}
