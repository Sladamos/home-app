package com.sladamos.book.api.request;

import java.util.List;

public record PatchSeriesRequest(String name, List<String> mainGenres) {}
