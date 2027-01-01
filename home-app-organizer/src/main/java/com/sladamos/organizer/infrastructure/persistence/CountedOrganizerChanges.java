package com.sladamos.organizer.infrastructure.persistence;

import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

/** Reads the version that the database triggers raise on every change of what the reminders read. */
public class CountedOrganizerChanges implements OrganizerChanges {

    private final JdbcTemplate jdbcTemplate;

    public CountedOrganizerChanges(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Long> version() {
        Long version = jdbcTemplate.queryForObject("SELECT version FROM organizer.change WHERE id = 1", Long.class);
        return Optional.ofNullable(version);
    }
}
