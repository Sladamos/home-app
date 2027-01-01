package com.sladamos.organizer.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.HomeApp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(classes = HomeApp.class)
@Testcontainers
class OrganizerChangesPostgresTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private OrganizerChanges organizerChanges;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void staysTheSameWhileTheOrganizerIsOnlyRead() {
        long before = organizerChanges.version().orElseThrow();

        jdbcTemplate.queryForList("SELECT id FROM organizer.task");

        assertThat(organizerChanges.version()).contains(before);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "UPDATE organizer.task SET title = title",
                "DELETE FROM organizer.task",
                "UPDATE organizer.shown_reminder SET shown_at = shown_at",
                "DELETE FROM organizer.shown_reminder",
                "UPDATE organizer.warranty SET name = name",
                "DELETE FROM organizer.shown_warranty_reminder",
                "TRUNCATE organizer.shown_reminder"
            })
    void changesWhenWhatTheRemindersReadChanges(String change) {
        long before = organizerChanges.version().orElseThrow();

        jdbcTemplate.execute(change);

        assertThat(organizerChanges.version().orElseThrow()).isGreaterThan(before);
    }
}
