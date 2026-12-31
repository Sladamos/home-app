package com.sladamos.core.guest.infrastructure;

import com.sladamos.core.guest.application.GuestCodes;
import com.sladamos.core.guest.application.GuestRepository;
import com.sladamos.core.guest.application.HostCodeStore;
import com.sun.jna.Platform;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

@Configuration
public class GuestConfiguration {

    @Bean
    public PostgresGuestLogins guestLogins(DataSource dataSource) {
        PostgresGuestLogins guestLogins = new PostgresGuestLogins(dataSource);
        if (guestLogins.isAvailable()) {
            GuestMigrations guestMigrations = new GuestMigrations(dataSource);
            guestMigrations.migrate();
        }
        return guestLogins;
    }

    @Bean
    public GuestRepository guestRepository(DataSource dataSource) {
        JdbcClient jdbcClient = JdbcClient.create(dataSource);
        DataSourceTransactionManager transactionManager = new DataSourceTransactionManager(dataSource);
        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);
        return new JdbcGuestRepository(jdbcClient, transactionTemplate);
    }

    @Bean
    public GuestHostLink guestHostLink(@Value("${home-app.guests.url-template}") String urlTemplate) {
        return new GuestHostLink(urlTemplate);
    }

    @Bean
    public HostCodeStore hostCodeStore(@Value("${home-app.guests.directory}") Path directory, JsonMapper jsonMapper) {
        SecretSeal secretSeal = Platform.isWindows() ? new WindowsSecretSeal() : new UnsealedSecret();
        HostCodeFolder folder = new HostCodeFolder(directory, jsonMapper);
        return new HostCodeFile(folder, secretSeal);
    }

    @Bean
    public HostVisitStarter hostVisitStarter(HostCodeStore hostCodeStore, GuestHostLink guestHostLink) {
        return new HostVisitStarter(hostCodeStore, guestHostLink);
    }

    @Bean
    public GuestCodes guestCodes(JsonMapper jsonMapper) {
        return new EncodedGuestCodes(jsonMapper);
    }
}
