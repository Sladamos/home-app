package com.sladamos.book.infrastructure.scanner;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("books.scanner")
public record ScannerProperties(String relay, String projectUrl, String publishableKey, String phoneApp) {}
