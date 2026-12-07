package com.sladamos.finance;

import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.InitializingBean;

public class FinanceMigrations implements InitializingBean {

    private static final String LOCATION = "classpath:finance/migration";
    private static final String HISTORY = "flyway_finance_history";

    private final DataSource dataSource;

    public FinanceMigrations(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void afterPropertiesSet() {
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .locations(LOCATION)
                .table(HISTORY)
                .baselineOnMigrate(true)
                .baselineVersion("0")
                .load();
        flyway.migrate();
    }
}
