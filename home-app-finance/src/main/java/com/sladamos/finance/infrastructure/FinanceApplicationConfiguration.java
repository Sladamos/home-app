package com.sladamos.finance.infrastructure;

import com.sladamos.finance.infrastructure.picture.FinancePictureProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties(FinancePictureProperties.class)
public class FinanceApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock financeClock() {
        return Clock.systemDefaultZone();
    }
}
