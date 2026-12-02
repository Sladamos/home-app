package com.sladamos.book.api.request;

import java.util.List;
import java.util.UUID;

public record SeriesOrderRequest(List<List<UUID>> parts) {}
