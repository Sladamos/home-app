package com.sladamos.flat.infrastructure.connection;

import com.sladamos.flat.application.sharing.SharedDatabaseAddress;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

@Component
public class SharedDataSourceFactory {

    private static final int MOST_CONNECTIONS = 2;

    private static final int CONNECTION_TIMEOUT_MILLIS = 10_000;

    private static final int IDLE_TIMEOUT_MILLIS = 60_000;

    private final String urlTemplate;

    public SharedDataSourceFactory(@Value("${flat.sharing.url-template}") String urlTemplate) {
        this.urlTemplate = urlTemplate;
    }

    public DataSource single(SharedDatabaseAddress address) {
        return new DriverManagerDataSource(urlOf(address), address.user(), address.password());
    }

    public HikariDataSource pool(SharedDatabaseAddress address) {
        HikariDataSource pool = new HikariDataSource();
        pool.setPoolName("shared-flats");
        pool.setJdbcUrl(urlOf(address));
        pool.setUsername(address.user());
        pool.setPassword(address.password());
        pool.setMaximumPoolSize(MOST_CONNECTIONS);
        pool.setMinimumIdle(0);
        pool.setIdleTimeout(IDLE_TIMEOUT_MILLIS);
        pool.setConnectionTimeout(CONNECTION_TIMEOUT_MILLIS);
        pool.setInitializationFailTimeout(-1);
        return pool;
    }

    private String urlOf(SharedDatabaseAddress address) {
        return urlTemplate
                .replace("{host}", address.host())
                .replace("{port}", String.valueOf(address.port()))
                .replace("{database}", address.database());
    }
}
