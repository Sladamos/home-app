package com.sladamos.organizer.infrastructure.files;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

class OrganizerFileSettingsTest {

    private final ApplicationContextRunner application =
            new ApplicationContextRunner().withUserConfiguration(SettingsOnly.class);

    @Configuration
    @PropertySource("classpath:organizer-module.properties")
    @EnableConfigurationProperties(OrganizerS3Properties.class)
    public static class SettingsOnly {}

    @Test
    void keepsFilesOnTheComputerWithoutACloud() {
        application.run(context -> assertThat(context.getEnvironment().getProperty("organizer.files.storage"))
                .isEqualTo("local"));
    }

    @Test
    void usesTheStorageAccountChosenForCoversWithItsOwnBucket() {
        application
                .withPropertyValues(
                        "books.covers.storage=s3",
                        "books.covers.s3.endpoint=https://s3.example.org",
                        "books.covers.s3.region=eu-west-1",
                        "books.covers.s3.bucket=books",
                        "books.covers.s3.access-key-id=key",
                        "books.covers.s3.secret-access-key=secret")
                .run(context -> {
                    assertThat(context.getEnvironment().getProperty("organizer.files.storage"))
                            .isEqualTo("s3");
                    assertThat(context.getBean(OrganizerS3Properties.class))
                            .isEqualTo(new OrganizerS3Properties(
                                    "https://s3.example.org", "eu-west-1", "organizer", "key", "secret"));
                });
    }
}
