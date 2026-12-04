package com.sladamos.launcher.setup;

public record CoverStorageSettings(
        String endpoint, String region, String bucket, String accessKeyId, String secretAccessKey) {}
