package com.sladamos.book.api.request;

import java.util.List;
import java.util.UUID;

public record PatchSeriesRequest(String name, List<String> mainGenres, List<List<UUID>> parts, List<UUID> unnumbered) {}
