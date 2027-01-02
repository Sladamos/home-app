package com.sladamos.sport.infrastructure;

import com.sladamos.sport.application.games.SportCsScoutService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SportGamesScheduler {

    private static final Logger log = LoggerFactory.getLogger(SportGamesScheduler.class);

    private final SportCsScoutService sportCsScoutService;

    public SportGamesScheduler(SportCsScoutService sportCsScoutService) {
        this.sportCsScoutService = sportCsScoutService;
    }

    @Scheduled(
            initialDelayString = "${home-app.sport.games.scout-every}",
            fixedDelayString = "${home-app.sport.games.scout-every}")
    public void scoutCsPlayers() {
        try {
            sportCsScoutService.scoutNext();
        } catch (RuntimeException exception) {
            log.debug("Reading the next CS player for the comparison failed; trying again later", exception);
        }
    }
}
