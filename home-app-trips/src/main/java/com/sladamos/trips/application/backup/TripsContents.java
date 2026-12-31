package com.sladamos.trips.application.backup;

import java.util.List;
import java.util.Map;

public record TripsContents(Map<String, List<Map<String, String>>> tables) {

    public List<Map<String, String>> rowsOf(String table) {
        return tables.getOrDefault(table, List.of());
    }
}
