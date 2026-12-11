package com.sladamos.finance.infrastructure.migration;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.jdbc.DatabaseDriver;
import org.springframework.stereotype.Component;

@Component
public class FinanceMigrations implements InitializingBean {

    private static final String SCRIPTS = "classpath:finance/migration/";

    private final DataSource dataSource;

    public FinanceMigrations(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void afterPropertiesSet() {
        String vendorScripts = SCRIPTS + vendor();
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations(SCRIPTS + "common", vendorScripts)
                .table("flyway_finance_history")
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
        flyway.migrate();
    }

    private String vendor() {
        try (Connection connection = dataSource.getConnection()) {
            String url = connection.getMetaData().getURL();
            return DatabaseDriver.fromJdbcUrl(url).getId();
        } catch (SQLException exception) {
            throw new IllegalStateException("Cannot read the kind of the database", exception);
        }
    }
}
