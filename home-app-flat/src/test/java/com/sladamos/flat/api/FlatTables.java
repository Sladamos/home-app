package com.sladamos.flat.api;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;

public class FlatTables {

    private static final List<String> FILLED =
            List.of("photo", "plan", "rating", "visit_check", "flat", "own_furniture", "purchase_step");

    private final JdbcTemplate jdbcTemplate;

    public FlatTables(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void clear() {
        FILLED.forEach(table -> jdbcTemplate.update("DELETE FROM flat." + table));
    }
}
