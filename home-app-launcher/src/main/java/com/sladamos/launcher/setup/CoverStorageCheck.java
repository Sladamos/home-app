package com.sladamos.launcher.setup;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Exception;

public class CoverStorageCheck {

    private static final Logger log = LoggerFactory.getLogger(CoverStorageCheck.class);

    private static final String PROBE = "homeapp-connection-check.jpg";
    private static final int FORBIDDEN = 403;
    private static final int UNAUTHORIZED = 401;
    private static final int NOT_FOUND = 404;

    public CheckOutcome check(CoverStorageSettings coverStorageSettings) {
        try (CoverStorageProbe coverStorageProbe = new CoverStorageProbe(coverStorageSettings)) {
            coverStorageProbe.look(PROBE);
            return CheckOutcome.CONNECTED;
        } catch (IllegalStateException | IllegalArgumentException exception) {
            return CheckOutcome.MISSING_SETTINGS;
        } catch (NoSuchBucketException exception) {
            return CheckOutcome.WRONG_BUCKET;
        } catch (S3Exception exception) {
            log.info("Checking the cover storage failed: {}", exception.getMessage());
            return outcomeOf(exception.statusCode());
        } catch (SdkClientException exception) {
            log.info("Checking the cover storage failed: {}", exception.getMessage());
            return CheckOutcome.STORAGE_UNREACHABLE;
        }
    }

    private CheckOutcome outcomeOf(int statusCode) {
        if (statusCode == FORBIDDEN || statusCode == UNAUTHORIZED) {
            return CheckOutcome.WRONG_KEYS;
        }
        if (statusCode == NOT_FOUND) {
            return CheckOutcome.WRONG_BUCKET;
        }
        return CheckOutcome.OTHER_PROBLEM;
    }
}
