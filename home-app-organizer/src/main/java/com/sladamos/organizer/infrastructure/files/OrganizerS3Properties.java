package com.sladamos.organizer.infrastructure.files;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("organizer.files.s3")
public record OrganizerS3Properties(
        String endpoint, String region, String bucket, String accessKeyId, String secretAccessKey) {}
