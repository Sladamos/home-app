package com.sladamos.finance.infrastructure.picture;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("home-app.finance.pictures")
public record FinancePictureProperties(Duration timeout, boolean allowLocalLinks) {}
