package com.sladamos.book.infrastructure.cover;

import java.net.URI;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Component
@ConditionalOnProperty(name = "books.covers.storage", havingValue = "s3")
public class S3CoverFiles implements CoverFiles, AutoCloseable {

    private static final String JPEG = "image/jpeg";

    private final S3Client s3Client;

    private final String bucket;

    public S3CoverFiles(S3StorageProperties properties) {
        requireSetting(properties.endpoint(), "endpoint");
        requireSetting(properties.region(), "region");
        requireSetting(properties.bucket(), "bucket");
        requireSetting(properties.accessKeyId(), "access-key-id");
        requireSetting(properties.secretAccessKey(), "secret-access-key");
        AwsBasicCredentials credentials =
                AwsBasicCredentials.create(properties.accessKeyId(), properties.secretAccessKey());
        StaticCredentialsProvider credentialsProvider = StaticCredentialsProvider.create(credentials);
        URI endpoint = URI.create(properties.endpoint());
        Region region = Region.of(properties.region());
        UrlConnectionHttpClient.Builder httpClient = UrlConnectionHttpClient.builder();
        this.bucket = properties.bucket();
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

    @Override
    public void write(String name, byte[] content) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(name)
                .contentType(JPEG)
                .build();
        RequestBody body = RequestBody.fromBytes(content);
        s3Client.putObject(request, body);
    }

    @Override
    public Optional<byte[]> read(String name) {
        GetObjectRequest request =
                GetObjectRequest.builder().bucket(bucket).key(name).build();
        try {
            ResponseBytes<GetObjectResponse> object = s3Client.getObjectAsBytes(request);
            return Optional.of(object.asByteArray());
        } catch (NoSuchKeyException missing) {
            return Optional.empty();
        }
    }

    @Override
    public void delete(String name) {
        DeleteObjectRequest request =
                DeleteObjectRequest.builder().bucket(bucket).key(name).build();
        s3Client.deleteObject(request);
    }

    @Override
    public void close() {
        s3Client.close();
    }

    private void requireSetting(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("books.covers.s3." + name + " must be set to store covers in S3");
        }
    }
}
