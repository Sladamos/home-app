package com.sladamos.trips;

import org.springframework.jdbc.core.JdbcTemplate;

public class TripsTestDatabase {

    private final JdbcTemplate jdbcTemplate;

    public TripsTestDatabase(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void empty() {
        jdbcTemplate.update("DELETE FROM trips.wish");
        jdbcTemplate.update("DELETE FROM trips.place");
        jdbcTemplate.update("DELETE FROM trips.stay");
        jdbcTemplate.update("DELETE FROM trips.cost");
        jdbcTemplate.update("DELETE FROM trips.trip");
        jdbcTemplate.update("DELETE FROM trips.person");
    }
}
