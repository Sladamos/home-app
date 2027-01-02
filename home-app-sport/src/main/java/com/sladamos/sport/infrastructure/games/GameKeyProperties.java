package com.sladamos.sport.infrastructure.games;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.sport.games.keys")
public record GameKeyProperties(String steam, String leetify, String riot) {}
