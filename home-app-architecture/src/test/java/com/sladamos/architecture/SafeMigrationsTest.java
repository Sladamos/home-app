package com.sladamos.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SafeMigrationsTest {

    @TempDir
    private Path migrations;

    private void migration(String name, String sql) throws IOException {
        Path file = migrations.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, sql);
    }

    @Test
    void findsMigrationsThatRemoveOrRenameWhatThePreviousReleaseUses() throws IOException {
        migration("common/V1__books.sql", "CREATE TABLE book (id UUID, title VARCHAR(200));");
        migration("common/V2__no_title.sql", "ALTER TABLE book DROP COLUMN title;");
        migration("postgresql/V3__shelf.sql", "alter table book rename column id to book_id;");
        migration("postgresql/V4__gone.sql", "Drop Table book;");
        migration("postgresql/V5__renamed.sql", "ALTER TABLE book RENAME TO volume;");

        SafeMigrations safeMigrations = new SafeMigrations(migrations, Set.of());

        assertThat(safeMigrations.unsafe())
                .containsExactlyInAnyOrder(
                        "common/V2__no_title.sql",
                        "postgresql/V3__shelf.sql",
                        "postgresql/V4__gone.sql",
                        "postgresql/V5__renamed.sql");
    }

    @Test
    void letsThroughTheMigrationsReleasedBeforeTheRule() throws IOException {
        migration("common/V2__no_title.sql", "ALTER TABLE book DROP COLUMN title;");

        SafeMigrations safeMigrations = new SafeMigrations(migrations, Set.of("common/V2__no_title.sql"));

        assertThat(safeMigrations.unsafe()).isEmpty();
    }

    @Test
    void letsThroughMigrationsThatOnlyAdd() throws IOException {
        migration("common/V1__books.sql", "CREATE TABLE book (id UUID);\nALTER TABLE book ADD COLUMN dropped_at DATE;");

        SafeMigrations safeMigrations = new SafeMigrations(migrations, Set.of());

        assertThat(safeMigrations.unsafe()).isEmpty();
    }

    @Test
    void ignoresARemovalWrittenInAComment() throws IOException {
        migration("common/V1__books.sql", "-- the next release may DROP COLUMN title\nCREATE TABLE book (id UUID);");

        SafeMigrations safeMigrations = new SafeMigrations(migrations, Set.of());

        assertThat(safeMigrations.unsafe()).isEmpty();
    }

    @Test
    void reportsAnAllowedMigrationThatNoLongerExists() throws IOException {
        migration("common/V1__books.sql", "CREATE TABLE book (id UUID);");

        SafeMigrations safeMigrations = new SafeMigrations(migrations, Set.of("common/V9__gone.sql"));

        assertThat(safeMigrations.unsafe()).containsExactly("common/V9__gone.sql is allowed but missing");
    }
}
