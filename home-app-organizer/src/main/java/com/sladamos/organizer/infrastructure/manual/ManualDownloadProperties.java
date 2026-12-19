package com.sladamos.organizer.infrastructure.manual;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("organizer.manuals")
public record ManualDownloadProperties(Duration answerTimeout, Duration fileTimeout, boolean allowLocalLinks) {}
