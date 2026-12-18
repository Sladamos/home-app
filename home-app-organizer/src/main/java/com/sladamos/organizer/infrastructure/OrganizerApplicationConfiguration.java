package com.sladamos.organizer.infrastructure;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class OrganizerApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock organizerClock() {
        return Clock.systemDefaultZone();
    }
}
