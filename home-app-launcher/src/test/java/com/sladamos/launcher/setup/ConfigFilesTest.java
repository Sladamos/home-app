package com.sladamos.launcher.setup;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigFilesTest {

    @TempDir
    private Path folder;

    private Properties propertiesOf(Path file) throws IOException {
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
        }
        return properties;
    }

    @Test
    void writesTheCloudSettingsSoThatEveryCharacterReadsBack() throws IOException {
        Path configFolder = folder.resolve("config");
        CloudSettings cloudSettings = new CloudSettings(
                new DatabaseSettings(
                        "jdbc:postgresql://db.example.org:5432/library", "czytelnik", " zażółć\\gęślą=jaźń#"),
                new CoverStorageSettings(
                        "https://abc.storage.supabase.co/storage/v1/s3", "eu-central-1", "books", "key", "s3cr:et"),
                true);

        new ConfigFiles(configFolder).writeCloud(cloudSettings);

        Properties main = propertiesOf(configFolder.resolve("application.properties"));
        Properties cloud = propertiesOf(configFolder.resolve("application-cloud-eu.properties"));
        assertThat(main.getProperty("spring.profiles.active")).isEqualTo("cloud-eu");
        assertThat(cloud.getProperty("spring.datasource.password")).isEqualTo(" zażółć\\gęślą=jaźń#");
        assertThat(cloud.getProperty("spring.datasource.username")).isEqualTo("czytelnik");
        assertThat(cloud.getProperty("books.covers.storage")).isEqualTo("s3");
        assertThat(cloud.getProperty("books.covers.s3.secret-access-key")).isEqualTo("s3cr:et");
        assertThat(cloud.getProperty("books.covers.s3.endpoint"))
                .isEqualTo("https://abc.storage.supabase.co/storage/v1/s3");
    }

    @Test
    void keepsTheLibraryOnThisComputer() throws IOException {
        Path configFolder = folder.resolve("config");

        new ConfigFiles(configFolder).writeLocal();

        assertThat(propertiesOf(configFolder.resolve("application.properties")).getProperty("spring.profiles.active"))
                .isEqualTo("local");
    }

    @Test
    void copiesTheChosenFilesAndActivatesTheirProfile() throws IOException {
        Path chosen = Files.createDirectories(folder.resolve("Pulpit"));
        Path cloudFile = Files.writeString(
                chosen.resolve("application-cloud-eu.properties"),
                "spring.datasource.url=jdbc:postgresql://db.example.org:5432/library\n"
                        + "spring.datasource.username=reader\n"
                        + "spring.datasource.password=secret\n"
                        + "books.covers.storage=s3\n"
                        + "books.covers.s3.bucket=books\n");
        Path configFolder = folder.resolve("config");
        ChosenConfig chosenConfig = new ChosenConfigReader().read(List.of(cloudFile));

        new ConfigFiles(configFolder).copyChosen(chosenConfig);

        assertThat(configFolder.resolve("application-cloud-eu.properties")).hasSameTextualContentAs(cloudFile);
        assertThat(propertiesOf(configFolder.resolve("application.properties")).getProperty("spring.profiles.active"))
                .isEqualTo("cloud-eu");
    }
}
