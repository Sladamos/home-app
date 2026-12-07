package com.sladamos.launcher.setup;

import java.net.URI;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;

public class CoverStorageProbe implements AutoCloseable {

    private final S3Client s3Client;
    private final String bucket;

    public CoverStorageProbe(CoverStorageSettings coverStorageSettings) {
        requireSetting(coverStorageSettings.endpoint());
        requireSetting(coverStorageSettings.region());
        requireSetting(coverStorageSettings.bucket());
        requireSetting(coverStorageSettings.accessKeyId());
        requireSetting(coverStorageSettings.secretAccessKey());
        AwsBasicCredentials credentials =
                AwsBasicCredentials.create(coverStorageSettings.accessKeyId(), coverStorageSettings.secretAccessKey());
        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(credentials);
        URI endpoint = URI.create(coverStorageSettings.endpoint());
        Region region = Region.of(coverStorageSettings.region());
        UrlConnectionHttpClient.Builder httpClient = UrlConnectionHttpClient.builder();
        this.bucket = coverStorageSettings.bucket();
        this.s3Client = S3Client.builder()
                .endpointOverride(endpoint)
                .region(region)
                .credentialsProvider(credentialsProvider)
                .forcePathStyle(true)
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .httpClientBuilder(httpClient)
                .build();
    }

    public void look(String name) {
        GetObjectRequest request =
                GetObjectRequest.builder().bucket(bucket).key(name).build();
        try {
            s3Client.getObjectAsBytes(request);
        } catch (NoSuchKeyException missing) {
            return;
        }
    }

    @Override
    public void close() {
        s3Client.close();
    }

    private void requireSetting(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("A cover storage setting is missing");
        }
    }
}
