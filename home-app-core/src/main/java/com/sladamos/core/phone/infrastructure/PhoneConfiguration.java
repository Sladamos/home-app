package com.sladamos.core.phone.infrastructure;

import com.sladamos.core.phone.application.PhoneAppDownload;
import com.sladamos.core.phone.application.PhoneRelay;
import com.sladamos.core.phone.application.RelayAddress;
import javax.sql.DataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

@Configuration
@EnableConfigurationProperties(PhoneProperties.class)
public class PhoneConfiguration {

    private static final String SUPABASE = "supabase";

    @Bean
    public PhoneRelay phoneRelay(PhoneProperties phoneProperties, DataSource dataSource) {
        if (!SUPABASE.equals(phoneProperties.relay())) {
            return new NoPhoneRelay();
        }
        PhoneMigrations phoneMigrations = new PhoneMigrations(dataSource);
        phoneMigrations.migrate();
        RelayAddress relayAddress = new RelayAddress(phoneProperties.projectUrl(), phoneProperties.publishableKey());
        JdbcClient jdbcClient = JdbcClient.create(dataSource);
        return new SupabasePhoneRelay(jdbcClient, relayAddress);
    }

    @Bean
    public PhoneAppDownload homeAppPhoneAppDownload(PhoneProperties phoneProperties) {
        return new PhoneAppDownload(phoneProperties.phoneApp());
    }
}
