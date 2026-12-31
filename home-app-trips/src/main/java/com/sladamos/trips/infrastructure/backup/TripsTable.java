package com.sladamos.trips.infrastructure.backup;

import java.util.Arrays;
import java.util.List;

/** Tables in the order in which they can be filled; a parent stands before its children. */
public enum TripsTable {
    PERSON("id", "id VARCHAR(63), name VARCHAR(40), active BOOLEAN"),
    TRIP(
            "id",
            "id UUID, place VARCHAR(120), starts_on DATE, ends_on DATE, note VARCHAR(2000), version INTEGER,"
                    + " changed_by VARCHAR(63), changed_at TIMESTAMP WITH TIME ZONE, trashed_on DATE"),
    PLACE(
            "id",
            "id UUID, trip_id UUID, name VARCHAR(120), planned_on DATE, planned_at TIME, note VARCHAR(2000),"
                    + " link VARCHAR(1000), sort_key DOUBLE PRECISION, version INTEGER, changed_by VARCHAR(63),"
                    + " changed_at TIMESTAMP WITH TIME ZONE, trashed_on DATE"),
    WISH("place_id, person_id", "place_id UUID, person_id VARCHAR(63), wants BOOLEAN, been BOOLEAN"),
    STAY(
            "id",
            "id UUID, trip_id UUID, name VARCHAR(120), starts_on DATE, ends_on DATE, check_in TIME, price BIGINT,"
                    + " booked BOOLEAN, address VARCHAR(300), link VARCHAR(1000), note VARCHAR(2000), version INTEGER,"
                    + " changed_by VARCHAR(63), changed_at TIMESTAMP WITH TIME ZONE, trashed_on DATE"),
    COST(
            "id",
            "id UUID, trip_id UUID, name VARCHAR(120), amount BIGINT, currency CHAR(3), rate NUMERIC(14,6),"
                    + " rate_on DATE, paid_by VARCHAR(63), version INTEGER, changed_by VARCHAR(63),"
                    + " changed_at TIMESTAMP WITH TIME ZONE, trashed_on DATE");

    private static final String COLUMN_SEPARATOR = ", (?=[a-z_]+ )";

    private final String order;

    private final List<TripsColumn> columns;

    TripsTable(String order, String columns) {
        this.order = order;
        this.columns = Arrays.stream(columns.split(COLUMN_SEPARATOR))
                .map(column -> column.split(" ", 2))
                .map(parts -> new TripsColumn(parts[0], parts[1]))
                .toList();
    }

    public String key() {
        return name().toLowerCase();
    }

    public String fullName() {
        return "trips." + key();
    }

    public String order() {
        return order;
    }

    public List<TripsColumn> columns() {
        return columns;
    }
}
