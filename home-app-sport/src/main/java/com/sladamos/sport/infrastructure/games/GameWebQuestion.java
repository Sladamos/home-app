package com.sladamos.sport.infrastructure.games;

import java.net.URI;
import java.util.Map;

public record GameWebQuestion(URI address, Map<String, String> headers, String unavailable) {

    public GameWebQuestion {
        headers = headers == null ? Map.of() : Map.copyOf(headers);
    }
}
