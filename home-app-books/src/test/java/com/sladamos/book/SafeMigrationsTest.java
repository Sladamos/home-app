package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.SafeMigrations;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafeMigrationsTest {

    @Test
    void keepsTheDatabaseUsableByThePreviousRelease() {
        SafeMigrations safeMigrations = new SafeMigrations(
                Path.of("src/main/resources/db/migration/books"),
                Set.of(
                        "h2/V7__copy_since.sql",
                        "postgresql/V7__copy_since.sql",
                        "postgresql/V21__scans_wait_for_the_computer.sql"));

        assertThat(safeMigrations.unsafe()).isEmpty();
    }
}
