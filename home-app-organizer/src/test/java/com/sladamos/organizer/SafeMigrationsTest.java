package com.sladamos.organizer;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.SafeMigrations;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafeMigrationsTest {

    @Test
    void keepsTheDatabaseUsableByThePreviousRelease() {
        SafeMigrations safeMigrations =
                new SafeMigrations(Path.of("src/main/resources/organizer/migration"), Set.of());

        assertThat(safeMigrations.unsafe()).isEmpty();
    }
}
