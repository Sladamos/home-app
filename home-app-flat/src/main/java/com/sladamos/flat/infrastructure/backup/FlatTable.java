package com.sladamos.flat.infrastructure.backup;

import java.util.Arrays;
import java.util.List;

/** Tables in the order in which they can be filled; a parent stands before its children. */
public enum FlatTable {
    PERSON("role", "role VARCHAR(8), name VARCHAR(40)"),
    FLAT(
            "entry_number",
            "id UUID, name VARCHAR(120), link VARCHAR(1000), contact VARCHAR(200), notes VARCHAR(5000), rent INTEGER,"
                    + " administration INTEGER, utilities INTEGER, deposit INTEGER, commission INTEGER,"
                    + " size NUMERIC(6,2), rooms INTEGER, floor INTEGER, commute_minutes INTEGER,"
                    + " amenities VARCHAR(100), bright INTEGER, quiet INTEGER, kitchen INTEGER, status VARCHAR(10),"
                    + " visit_at TIMESTAMP, trashed_on DATE"),
    RATING("flat_id, person", "flat_id UUID, person VARCHAR(8), stars INTEGER"),
    VISIT_CHECK("flat_id, checked", "flat_id UUID, checked VARCHAR(20), answer VARCHAR(8)"),
    PHOTO("entry_number", "id UUID, flat_id UUID, purpose VARCHAR(12), kind VARCHAR(8)"),
    PLAN("flat_id", "flat_id UUID, revision INTEGER, layout TEXT"),
    OWN_FURNITURE(
            "entry_number",
            "id UUID, name VARCHAR(60), look VARCHAR(20), color VARCHAR(7), width INTEGER, depth INTEGER,"
                    + " height INTEGER"),
    REQUIREMENT("criterion", "criterion VARCHAR(10), weight INTEGER, required BOOLEAN, limit_value INTEGER"),
    PURCHASE(
            "id",
            "id INTEGER, price INTEGER, contribution INTEGER, saved INTEGER, monthly_saving INTEGER,"
                    + " interest NUMERIC(4,2), years INTEGER, extra_costs NUMERIC(4,2)"),
    PURCHASE_STEP("step", "step VARCHAR(20)");

    private final String order;

    private final List<FlatColumn> columns;

    FlatTable(String order, String columns) {
        this.order = order;
        this.columns = Arrays.stream(columns.split(", "))
                .map(column -> column.split(" "))
                .map(parts -> new FlatColumn(parts[0], parts[1]))
                .toList();
    }

    public String key() {
        return name().toLowerCase();
    }

    public String fullName() {
        return "flat." + key();
    }

    public String order() {
        return order;
    }

    public List<FlatColumn> columns() {
        return columns;
    }
}
