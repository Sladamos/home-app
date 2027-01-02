package com.sladamos.sport.infrastructure;

import com.sladamos.sport.infrastructure.files.SportS3Properties;
import com.sladamos.sport.infrastructure.games.GameKeyProperties;
import com.sladamos.sport.infrastructure.games.GameWebProperties;
import com.sladamos.sport.infrastructure.games.LolProProperties;
import com.sladamos.sport.infrastructure.maps.SportMapProperties;
import com.sladamos.sport.infrastructure.web.SportWebProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({
    SportS3Properties.class,
    SportWebProperties.class,
    SportMapProperties.class,
    GameWebProperties.class,
    GameKeyProperties.class,
    LolProProperties.class
})
public class SportApplicationConfiguration {

    @Bean(defaultCandidate = false)
    public Clock sportClock() {
        return Clock.systemDefaultZone();
    }
}
