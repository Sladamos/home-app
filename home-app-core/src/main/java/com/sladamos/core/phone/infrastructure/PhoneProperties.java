package com.sladamos.core.phone.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.phones")
public record PhoneProperties(String relay, String projectUrl, String publishableKey, String phoneApp) {}
