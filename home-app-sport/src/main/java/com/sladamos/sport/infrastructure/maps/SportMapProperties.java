package com.sladamos.sport.infrastructure.maps;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.sport.maps")
public record SportMapProperties(
        SportMapLayer street,
        SportMapLayer topographic,
        SportMapLayer hikingTrails,
        SportMapLayer cyclingTrails,
        SportMapLayer seaMarks,
        String windAddress) {}
