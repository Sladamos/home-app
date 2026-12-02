package com.sladamos.book.api.request;

import java.util.List;

public record PutSeriesRequest(String name, List<String> mainGenres) {}
