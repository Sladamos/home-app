package com.sladamos.organizer.infrastructure;

import com.sladamos.organizer.infrastructure.files.OrganizerS3Properties;
import com.sladamos.organizer.infrastructure.manual.ManualDownloadProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({OrganizerS3Properties.class, ManualDownloadProperties.class})
public class OrganizerApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock organizerClock() {
        return Clock.systemDefaultZone();
    }
}
