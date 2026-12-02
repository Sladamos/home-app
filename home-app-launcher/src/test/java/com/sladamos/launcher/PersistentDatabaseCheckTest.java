package com.sladamos.launcher;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class PersistentDatabaseCheckTest {

    private final PersistentDatabaseCheck persistentDatabaseCheck = new PersistentDatabaseCheck();

    @Test
    void startsWithTheLibraryFileOnDisk() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:h2:file:C:/Users/reader/HomeAppBooks/data/bookdb");

        assertThatCode(() -> persistentDatabaseCheck.verify(environment)).doesNotThrowAnyException();
    }

    @Test
    void startsWithTheCloudDatabase() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:postgresql://db.example:5432/postgres");

        assertThatCode(() -> persistentDatabaseCheck.verify(environment)).doesNotThrowAnyException();
    }

    @Test
    void refusesToStartWhenTheProfileHasNoDatabase() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("cloud-ue");

        assertThatThrownBy(() -> persistentDatabaseCheck.verify(environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("cloud-ue");
    }

    @Test
    void refusesToStartOnADatabaseThatForgetsEverythingOnClose() {
        MockEnvironment environment = new MockEnvironment().withProperty("spring.datasource.url", "jdbc:h2:mem:bookdb");

        assertThatThrownBy(() -> persistentDatabaseCheck.verify(environment)).isInstanceOf(IllegalStateException.class);
    }
}
