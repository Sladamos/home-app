package com.sladamos.book;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookMigrationTest {

    private final String url = "jdbc:h2:mem:migration-" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    private Flyway flywayUpTo(String version) {
        return Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration/books/common", "classpath:db/migration/books/h2")
                .table("flyway_books_history")
                .target(version)
                .load();
    }

    private void execute(String... statements) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
                Statement statement = connection.createStatement()) {
            for (String sql : statements) {
                statement.execute(sql);
            }
        }
    }

    private List<String> query(String sql) throws SQLException {
        List<String> rows = new ArrayList<>();
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
                Statement statement = connection.createStatement();
                ResultSet result = statement.executeQuery(sql)) {
            int columns = result.getMetaData().getColumnCount();
            while (result.next()) {
                List<String> values = new ArrayList<>();
                for (int column = 1; column <= columns; column++) {
                    values.add(String.valueOf(result.getObject(column)));
                }
                rows.add(String.join("|", values));
            }
        }
        return rows;
    }

    private String legacyBook(String title, String status, String borrowedBy, int rating, String description) {
        return legacyBook(title, status, borrowedBy, rating, description, "' '");
    }

    private String legacyBook(
            String title, String status, String borrowedBy, int rating, String description, String isbn) {
        return "INSERT INTO book (id, title, status, borrowed_by, rating, description, favorite, isbn, publisher)"
                + " VALUES (RANDOM_UUID(), '" + title + "', '" + status + "', " + borrowedBy + ", " + rating + ", "
                + description + ", FALSE, " + isbn + ", '')";
    }

    @BeforeEach
    void createLegacyData() throws SQLException {
        flywayUpTo("2").migrate();
        execute(
                legacyBook("Shelf", "ON_SHELF", "NULL", 0, "' '"),
                legacyBook("Wished", "WANT_TO_READ", "NULL", 5, "'Opis'"),
                legacyBook("Reading", "CURRENTLY_READING", "NULL", 3, "NULL", "'9878375780598'"),
                legacyBook("Finished", "FINISHED_READING", "NULL", 4, "NULL", "'9788308060161'"),
                legacyBook("Lent", "BORROWED", "' Jan '", 0, "NULL"),
                "INSERT INTO author (id, name) VALUES (RANDOM_UUID(), '  J.K.   Rowling ')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Science Fiction')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Sci-Fi')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Sci Fi')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'SCIFI')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Młodzieżowa')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Młodziezowa')",
                genreOf("Lent", "Młodzieżowa"),
                genreOf("Finished", "Młodzieżowa"),
                genreOf("Finished", "Młodziezowa"),
                genreOf("Shelf", "Sci-Fi"),
                genreOf("Shelf", "Sci Fi"),
                genreOf("Wished", "Sci-Fi"),
                genreOf("Reading", "Sci-Fi"),
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Kryminał, Thriller')",
                "INSERT INTO genre (id, name) VALUES (RANDOM_UUID(), 'Fantasy, Sci-Fi')",
                genreOf("Lent", "Kryminał, Thriller"),
                genreOf("Reading", "Kryminał, Thriller"),
                genreOf("Wished", "Fantasy, Sci-Fi"));
        flywayUpTo("11").migrate();
        execute(
                "INSERT INTO series (id, name, name_key) VALUES (RANDOM_UUID(), 'Diuna', 'diuna')",
                "INSERT INTO series_genre SELECT s.id, g.id FROM series s, genre g WHERE g.name = 'SCIFI'",
                "INSERT INTO series_genre SELECT s.id, g.id FROM series s, genre g WHERE g.name = 'Fantasy, Sci-Fi'",
                "INSERT INTO series (id, name, name_key) VALUES (RANDOM_UUID(), 'Pusta', 'pusta')",
                "INSERT INTO series_genre SELECT s.id, g.id FROM series s, genre g WHERE s.name = 'Pusta'"
                        + " AND g.name = 'SCIFI'",
                "UPDATE book SET series_id = (SELECT id FROM series WHERE name = 'Diuna'), series_slot = 'UNNUMBERED'"
                        + " WHERE title = 'Shelf'");
        flywayUpTo("latest").migrate();
    }

    private String genreOf(String title, String genre) {
        return "INSERT INTO book_genre SELECT b.id, g.id FROM book b, genre g WHERE b.title = '" + title
                + "' AND g.name = '" + genre + "'";
    }

    @Test
    void shouldSplitLegacyStatusIntoCopyAndReadingState() throws SQLException {
        assertThat(query("SELECT title, copy_status, copy_person, reading_status FROM book ORDER BY title"))
                .containsExactly(
                        "Finished|ON_SHELF|null|FINISHED",
                        "Lent|LENT_TO|Jan|NOT_READ",
                        "Reading|ON_SHELF|null|READING",
                        "Shelf|ON_SHELF|null|NOT_READ",
                        "Wished|WISHLIST|null|NOT_READ");
    }

    @Test
    void shouldTurnZeroRatingAndBlankTextsIntoMissingValues() throws SQLException {
        assertThat(query("SELECT title, rating, description, publisher FROM book ORDER BY title"))
                .containsExactly(
                        "Finished|4|null|null",
                        "Lent|null|null|null",
                        "Reading|3|null|null",
                        "Shelf|null|null|null",
                        "Wished|5|Opis|null");
        assertThat(query("SELECT COUNT(*) FROM book WHERE isbn IS NULL")).containsExactly("3");
    }

    @Test
    void shouldFixMistypedIsbnsKeepingTheWrittenFormat() throws SQLException {
        assertThat(query("SELECT title, isbn FROM book WHERE isbn IS NOT NULL ORDER BY title"))
                .containsExactly("Finished|978-83-08-06016-2", "Reading|978-83-7578-059-8");
    }

    @Test
    void shouldStartWithoutTrashAndCoverReference() throws SQLException {
        assertThat(query("SELECT COUNT(*) FROM book WHERE trashed_at IS NULL AND cover_id IS NULL"))
                .containsExactly("5");
    }

    @Test
    void shouldDateOngoingLoansFromTheMigrationDay() throws SQLException {
        assertThat(query("SELECT title FROM book WHERE copy_since = CURRENT_DATE"))
                .containsExactly("Lent");
        assertThat(query("SELECT COUNT(*) FROM book WHERE copy_since IS NULL")).containsExactly("4");
    }

    @Test
    void shouldComputeNameKeysOfAuthorsAndGenres() throws SQLException {
        assertThat(query("SELECT name_key FROM author")).containsExactly("j.k. rowling");
        assertThat(query("SELECT name, name_key FROM genre ORDER BY name"))
                .containsExactly(
                        "Fantasy|fantasy",
                        "Kryminał|kryminal",
                        "Młodzieżowa|mlodziezowa",
                        "Sci-Fi|scifi",
                        "Science Fiction|sciencefiction",
                        "Thriller|thriller");
    }

    @Test
    void shouldMergeGenresSpelledDifferentlyIntoTheMostUsedSpelling() throws SQLException {
        assertThat(query("SELECT b.title, g.name FROM book_genre bg JOIN book b ON b.id = bg.book_id"
                        + " JOIN genre g ON g.id = bg.genre_id WHERE g.name LIKE 'Sci%' ORDER BY b.title"))
                .containsExactly("Reading|Sci-Fi", "Shelf|Sci-Fi", "Wished|Sci-Fi");
        assertThat(query("SELECT b.title FROM book_genre bg JOIN book b ON b.id = bg.book_id"
                        + " JOIN genre g ON g.id = bg.genre_id WHERE g.name = 'Młodzieżowa' ORDER BY b.title"))
                .containsExactly("Finished", "Lent");
        assertThat(query("SELECT g.name FROM series_genre sg JOIN genre g ON g.id = sg.genre_id"
                        + " WHERE g.name LIKE 'Sci%'"))
                .containsExactly("Sci-Fi");
    }

    @Test
    void shouldRemoveSeriesWithoutBooksAndKeepTheOthers() throws SQLException {
        assertThat(query("SELECT name FROM series")).containsExactly("Diuna");
        assertThat(query("SELECT COUNT(*) FROM series_genre sg JOIN series s ON s.id = sg.series_id"
                        + " WHERE s.name = 'Diuna'"))
                .containsExactly("2");
    }

    @Test
    void shouldSplitGenresWrittenWithACommaIntoSeparateGenres() throws SQLException {
        assertThat(query("SELECT b.title, g.name FROM book_genre bg JOIN book b ON b.id = bg.book_id"
                        + " JOIN genre g ON g.id = bg.genre_id WHERE b.title IN ('Lent', 'Reading', 'Wished')"
                        + " ORDER BY b.title, g.name"))
                .containsExactly(
                        "Lent|Kryminał",
                        "Lent|Młodzieżowa",
                        "Lent|Thriller",
                        "Reading|Kryminał",
                        "Reading|Sci-Fi",
                        "Reading|Thriller",
                        "Wished|Fantasy",
                        "Wished|Sci-Fi");
        assertThat(query("SELECT g.name FROM series_genre sg JOIN genre g ON g.id = sg.genre_id ORDER BY g.name"))
                .containsExactly("Fantasy", "Sci-Fi");
        assertThat(query("SELECT name FROM genre WHERE name LIKE '%,%'")).isEmpty();
    }
}
