package com.sladamos.core.guest.infrastructure;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

public class GuestMigrations {

    private final DataSource dataSource;

    public GuestMigrations(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:core/guest-migration/postgresql")
                .table("flyway_core_guest_history")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
        flyway.migrate();
    }
}
