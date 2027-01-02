package com.sladamos.sport.infrastructure.games;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record CsScoutedDocument(
        String steamId, Integer faceitLevel, Map<String, Double> habits, List<String> teammates, Instant readAt) {}
