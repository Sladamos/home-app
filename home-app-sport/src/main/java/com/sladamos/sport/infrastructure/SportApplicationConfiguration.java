package com.sladamos.sport.infrastructure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class SportApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock sportClock() {
        return Clock.systemDefaultZone();
    }
}
