package com.sladamos.flat.infrastructure.connection;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration
public class FlatDatabaseConfiguration {

    @Bean(defaultCandidate = false)
    public PlatformTransactionManager flatTransactionManager(FlatDatabase flatDatabase) {
        return new JdbcTransactionManager(flatDatabase.dataSource());
    }

    @Bean(defaultCandidate = false)
    public JdbcClient flatJdbcClient(FlatDatabase flatDatabase) {
        return JdbcClient.create(flatDatabase.dataSource());
    }
}
