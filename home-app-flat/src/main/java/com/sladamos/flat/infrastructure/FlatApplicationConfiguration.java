package com.sladamos.flat.infrastructure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class FlatApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock flatClock() {
        return Clock.systemDefaultZone();
    }
}
