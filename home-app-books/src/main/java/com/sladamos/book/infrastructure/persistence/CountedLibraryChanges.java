package com.sladamos.book.infrastructure.persistence;

import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

/** Reads the version that the database triggers raise on every change of the library. */
public class CountedLibraryChanges implements LibraryChanges {

    private final JdbcTemplate jdbcTemplate;

    public CountedLibraryChanges(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<Long> version() {
        Long version = jdbcTemplate.queryForObject("SELECT version FROM library_change WHERE id = 1", Long.class);
        return Optional.ofNullable(version);
    }
}
