package com.sladamos.launcher.setup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ChosenConfigReaderTest {

    private final ChosenConfigReader chosenConfigReader = new ChosenConfigReader();

    @TempDir
    private Path folder;

    private Path file(String name, String content) throws IOException {
        return Files.writeString(folder.resolve(name), content);
    }

    @Test
    void readsTheCloudSettingsOfTheProfileTheMainFileActivates() throws IOException {
        Path main = file("application.properties", "spring.profiles.active=cloud-eu\n");
        Path cloud = file(
                "application-cloud-eu.properties",
                "spring.datasource.url=jdbc:postgresql://db.example.org:5432/library\n"
                        + "spring.datasource.username=reader\n"
                        + "spring.datasource.password=secret\n"
                        + "books.covers.storage=s3\n"
                        + "books.covers.s3.endpoint=https://s3.example.org\n"
                        + "books.covers.s3.region=eu-central-1\n"
                        + "books.covers.s3.bucket=books\n"
                        + "books.covers.s3.access-key-id=key\n"
                        + "books.covers.s3.secret-access-key=secret-key\n");
        Path other = file("application-test.properties", "spring.datasource.url=jdbc:h2:mem:other\n");

        ChosenConfig chosenConfig = chosenConfigReader.read(List.of(main, cloud, other));

        assertThat(chosenConfig.profile()).isEqualTo("cloud-eu");
        assertThat(chosenConfig.hasMainFile()).isTrue();
        assertThat(chosenConfig.cloudSettings())
                .isEqualTo(new CloudSettings(
                        new DatabaseSettings("jdbc:postgresql://db.example.org:5432/library", "reader", "secret"),
                        new CoverStorageSettings(
                                "https://s3.example.org", "eu-central-1", "books", "key", "secret-key"),
                        true));
    }

    @Test
    void keepsCoversOnTheComputerWhenTheProfileDoesNotStoreThemInTheCloud() throws IOException {
        Path cloud = file("application-cloud-eu.properties", "spring.datasource.url=jdbc:postgresql://db/library\n");

        ChosenConfig chosenConfig = chosenConfigReader.read(List.of(cloud));

        assertThat(chosenConfig.hasMainFile()).isFalse();
        assertThat(chosenConfig.cloudSettings().coversInCloud()).isFalse();
    }

    @Test
    void refusesFilesThatAreNotHomeAppConfiguration() throws IOException {
        Path notes = file("klucz.txt", "secret");

        assertThatThrownBy(() -> chosenConfigReader.read(List.of(notes)))
                .isInstanceOfSatisfying(SetupProblemException.class, problem -> assertThat(problem.checkOutcome())
                        .isEqualTo(CheckOutcome.NOT_CONFIG_FILES));
    }

    @Test
    void refusesAMainFileWithoutTheFileOfItsProfile() throws IOException {
        Path main = file("application.properties", "spring.profiles.active=cloud-eu\n");

        assertThatThrownBy(() -> chosenConfigReader.read(List.of(main)))
                .isInstanceOfSatisfying(SetupProblemException.class, problem -> assertThat(problem.checkOutcome())
                        .isEqualTo(CheckOutcome.NO_CLOUD_PROFILE));
    }
}
