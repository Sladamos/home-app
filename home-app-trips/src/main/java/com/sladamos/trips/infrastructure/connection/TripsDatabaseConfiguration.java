package com.sladamos.trips.infrastructure.connection;

import java.time.Clock;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
@EnableScheduling
public class TripsDatabaseConfiguration {

    @Bean(defaultCandidate = false)
    public DataSource tripsDataSource(TripsDatabase tripsDatabase) {
        return new TripsDataSource(tripsDatabase);
    }

    @Bean(defaultCandidate = false)
    public JdbcClient tripsJdbcClient(@Qualifier("tripsDataSource") DataSource tripsDataSource) {
        return JdbcClient.create(tripsDataSource);
    }

    @Bean(defaultCandidate = false)
    public PlatformTransactionManager tripsTransactionManager(
            @Qualifier("tripsDataSource") DataSource tripsDataSource) {
        return new JdbcTransactionManager(tripsDataSource);
    }

    @Bean(defaultCandidate = false)
    public Clock tripsClock() {
        return Clock.systemDefaultZone();
    }
}
