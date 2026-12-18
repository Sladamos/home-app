package com.sladamos.organizer.infrastructure.files;

import com.sladamos.organizer.domain.exception.OrganizerStorageException;
import java.net.URI;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

@Component
@ConditionalOnProperty(prefix = "organizer", name = "files.storage", havingValue = "s3")
public class S3OrganizerFiles implements OrganizerFiles, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(S3OrganizerFiles.class);

    private static final String UNAVAILABLE = "organizer.proof.storage";
    private static final String MISSING_BUCKET = "NoSuchBucket";
    private static final int NOT_FOUND = 404;

    private final S3Client s3Client;
    private final String bucket;

    public S3OrganizerFiles(OrganizerS3Properties properties) {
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
    public void write(OrganizerFile file, byte[] content) {
        try {
            writeCreatingBucket(file, content);
        } catch (SdkException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    @Override
    public Optional<byte[]> read(OrganizerFile file) {
        GetObjectRequest request =
                GetObjectRequest.builder().bucket(bucket).key(file.name()).build();
        try {
            ResponseBytes<GetObjectResponse> object = s3Client.getObjectAsBytes(request);
            return Optional.of(object.asByteArray());
        } catch (S3Exception exception) {
            if (exception.statusCode() == NOT_FOUND) {
                return Optional.empty();
            }
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        } catch (SdkException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    @Override
    public void delete(OrganizerFile file) {
        DeleteObjectRequest request =
                DeleteObjectRequest.builder().bucket(bucket).key(file.name()).build();
        try {
            s3Client.deleteObject(request);
        } catch (SdkException exception) {
            throw new OrganizerStorageException(UNAVAILABLE, exception);
        }
    }

    @Override
    public void close() {
        s3Client.close();
    }

    private void writeCreatingBucket(OrganizerFile file, byte[] content) {
        try {
            put(file, content);
        } catch (S3Exception exception) {
            if (!isBucketMissing(exception)) {
                throw exception;
            }
            log.info("Creating the private bucket {} for the files of the organizer", bucket);
            CreateBucketRequest request =
                    CreateBucketRequest.builder().bucket(bucket).build();
            s3Client.createBucket(request);
            put(file, content);
        }
    }

    private void put(OrganizerFile file, byte[] content) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(file.name())
                .contentType(file.contentType())
                .build();
        RequestBody body = RequestBody.fromBytes(content);
        s3Client.putObject(request, body);
    }

    private boolean isBucketMissing(S3Exception exception) {
        return Optional.ofNullable(exception.awsErrorDetails())
                .map(AwsErrorDetails::errorCode)
                .filter(MISSING_BUCKET::equals)
                .isPresent();
    }

    private void requireSetting(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("organizer.files.s3." + name + " must be set to store files in S3");
        }
    }
}
