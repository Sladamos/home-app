package com.sladamos.book.api;

import java.util.UUID;

public record BookWithoutIsbnResponse(UUID id, String title) {}
