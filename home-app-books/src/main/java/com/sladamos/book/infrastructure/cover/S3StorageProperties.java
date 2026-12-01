package com.sladamos.book.infrastructure.cover;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("books.covers.s3")
public record S3StorageProperties(
        String endpoint, String region, String bucket, String accessKeyId, String secretAccessKey) {}
