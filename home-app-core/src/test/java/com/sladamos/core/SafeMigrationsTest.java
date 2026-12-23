package com.sladamos.core;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.SafeMigrations;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafeMigrationsTest {

    @Test
    void keepsTheDatabaseUsableByThePreviousRelease() {
        SafeMigrations safeMigrations =
                new SafeMigrations(Path.of("src/main/resources/core/migration"), Set.of());

        assertThat(safeMigrations.unsafe()).isEmpty();
    }
}
