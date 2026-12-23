package com.sladamos.finance;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.architecture.SafeMigrations;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SafeMigrationsTest {

    @Test
    void keepsTheDatabaseUsableByThePreviousRelease() {
        SafeMigrations safeMigrations = new SafeMigrations(
                Path.of("src/main/resources/finance/migration"), Set.of("common/V6__day_of_recurring_expenses.sql"));

        assertThat(safeMigrations.unsafe()).isEmpty();
    }
}
