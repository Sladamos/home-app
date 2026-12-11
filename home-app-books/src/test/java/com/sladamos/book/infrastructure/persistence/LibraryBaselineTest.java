package com.sladamos.book.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class LibraryBaselineTest {

    private final JdbcDataSource dataSource = new JdbcDataSource();

    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void openDatabase() {
        dataSource.setURL("jdbc:h2:mem:baseline-" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        jdbcTemplate = new JdbcTemplate(dataSource);
    }

    @Test
    void createsTheLibraryNextToTablesOfAnotherModule() {
        jdbcTemplate.execute("CREATE TABLE \"flyway_finance_history\" (id INT)");

        migrate();

        assertThat(firstVersions()).isEqualTo("1");
        assertThat(books()).isZero();
    }

    @Test
    void createsTheLibraryInAnEmptyDatabase() {
        migrate();

        assertThat(firstVersions()).isEqualTo("1");
        assertThat(books()).isZero();
    }

    @Test
    void keepsALibraryFromBeforeTheMigrations() {
        Flyway first = locations().table("other_history").target("1").load();
        first.migrate();
        jdbcTemplate.execute("DROP TABLE \"other_history\"");
        jdbcTemplate.execute("INSERT INTO author (id, name) VALUES (RANDOM_UUID(), 'Stanisław Lem')");

        migrate();

        Integer authors = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM author", Integer.class);
        assertThat(authors).isEqualTo(1);
        assertThat(books()).isZero();
    }

    private void migrate() {
        FluentConfiguration configuration = locations()
                .table("flyway_books_history")
                .baselineOnMigrate(true)
                .baselineVersion("1");
        new LibraryBaseline().customize(configuration);
        Flyway flyway = configuration.target("3").load();
        flyway.migrate();
    }

    private FluentConfiguration locations() {
        return Flyway.configure()
                .dataSource(dataSource)
                .locations("classpath:db/migration/books/common", "classpath:db/migration/books/h2");
    }

    private String firstVersions() {
        return jdbcTemplate.queryForObject(
                "SELECT \"version\" FROM \"flyway_books_history\" WHERE \"type\" = 'SQL'"
                        + " ORDER BY \"installed_rank\" FETCH FIRST 1 ROW ONLY",
                String.class);
    }

    private Integer books() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM book", Integer.class);
    }
}
