package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@Testcontainers
class CoverFilesMigrationPostgresTest {

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @TempDir
    private Path coverDirectory;

    private Flyway flyway(String target, CoverFilesMigration coverFilesMigration) {
        return Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration/books/common", "classpath:db/migration/books/postgresql")
                .table("flyway_books_history")
                .javaMigrations(coverFilesMigration)
                .target(target)
                .load();
    }

    private Connection connection() throws Exception {
        return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
    }

    @Test
    void shouldMoveLargeObjectCoversToFilesOnPostgres() throws Exception {
        LocalCoverFiles localCoverFiles = new LocalCoverFiles(coverDirectory);
        ScaledCoverStorage scaledCoverStorage = new ScaledCoverStorage(new CoverImageProcessor(), localCoverFiles);
        CoverFilesMigration coverFilesMigration = new CoverFilesMigration(scaledCoverStorage);
        flyway("5", coverFilesMigration).migrate();
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(120, 180, BufferedImage.TYPE_INT_RGB), "png", png);
        UUID bookId = UUID.randomUUID();
        try (Connection connection = connection();
                PreparedStatement insert = connection.prepareStatement("INSERT INTO book (id, title, status, favorite,"
                        + " cover_image) VALUES (?, 'Diuna', 'ON_SHELF', FALSE, lo_from_bytea(0, ?))")) {
            insert.setObject(1, bookId);
            insert.setBytes(2, png.toByteArray());
            insert.executeUpdate();
        }

        flyway("latest", coverFilesMigration).migrate();

        try (Connection connection = connection();
                PreparedStatement select = connection.prepareStatement("SELECT cover_id FROM book WHERE id = ?")) {
            select.setObject(1, bookId);
            try (ResultSet row = select.executeQuery()) {
                row.next();
                CoverId coverId = new CoverId(row.getObject(1, UUID.class));
                assertThat(scaledCoverStorage.load(coverId, CoverVariant.FULL)).isPresent();
            }
        }
    }
}
