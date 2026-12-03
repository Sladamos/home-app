package com.sladamos.book.infrastructure.lookup;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("books.lookup")
public record LookupProperties(
        String nationalLibraryUrl,
        String eIsbnUrl,
        String openLibraryUrl,
        String openLibraryCoversUrl,
        String wikidataUrl,
        Duration timeout,
        Duration gapBetweenCalls) {}
