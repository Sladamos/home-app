package com.sladamos.book.infrastructure.lookup;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("books.lookup")
public record LookupProperties(
        String nationalLibraryUrl,
        String libraryOfCongressUrl,
        String eIsbnUrl,
        String openLibraryUrl,
        String openLibraryCoversUrl,
        String wikidataUrl,
        String internetArchiveUrl,
        Duration timeout,
        Duration gapBetweenCalls,
        boolean allowLocalLinks) {}
