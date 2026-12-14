package com.sladamos.core.phone.infrastructure;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;

public class PhoneMigrations {

    private final DataSource dataSource;

    public PhoneMigrations(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public void migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:core/migration/postgresql")
                .table("flyway_core_history")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
        flyway.migrate();
    }
}
