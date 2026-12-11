package com.sladamos.finance.infrastructure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class FinanceApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock financeClock() {
        return Clock.systemDefaultZone();
    }
}
