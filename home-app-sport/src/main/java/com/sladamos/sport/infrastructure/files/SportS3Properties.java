package com.sladamos.sport.infrastructure.files;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("sport.files.s3")
public record SportS3Properties(
        String endpoint, String region, String bucket, String accessKeyId, String secretAccessKey) {}
