package com.sladamos.sport.infrastructure.web;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.sport.web")
public record SportWebProperties(
        Duration answerTimeout,
        URI routingAddress,
        String hikeProfile,
        String rideProfile,
        URI heightsAddress,
        URI chessAddress) {}
