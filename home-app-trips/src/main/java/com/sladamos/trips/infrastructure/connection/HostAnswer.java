package com.sladamos.trips.infrastructure.connection;

import java.time.Instant;
import java.util.Optional;
import javax.sql.DataSource;

public record HostAnswer(DataSource dataSource, Instant askedAt, boolean reachable, Optional<String> login) {}
