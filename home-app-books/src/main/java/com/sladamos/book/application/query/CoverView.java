package com.sladamos.book.application.query;

import java.util.UUID;

public record CoverView(UUID coverId, String color, Integer volumeNumber) {}
