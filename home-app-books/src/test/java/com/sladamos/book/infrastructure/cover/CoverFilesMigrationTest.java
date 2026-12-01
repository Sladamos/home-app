package com.sladamos.book.infrastructure.cover;

import static org.assertj.core.api.Assertions.assertThat;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverVariant;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import javax.imageio.ImageIO;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CoverFilesMigrationTest {

    private final String url = "jdbc:h2:mem:covers-" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1";

    @TempDir
    private Path coverDirectory;

    private Flyway flyway(String target, CoverFilesMigration coverFilesMigration) {
        return Flyway.configure()
                .dataSource(url, "sa", "")
                .locations("classpath:db/migration/books/common", "classpath:db/migration/books/h2")
                .table("flyway_books_history")
                .javaMigrations(coverFilesMigration)
                .target(target)
                .load();
    }

    private byte[] png() throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(120, 180, BufferedImage.TYPE_INT_RGB), "png", output);
        return output.toByteArray();
    }

    private void insertBook(UUID id, byte[] cover) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
                PreparedStatement insert = connection.prepareStatement(
                        "INSERT INTO book (id, title, status, favorite, cover_image) VALUES (?, 'Diuna', 'ON_SHELF', FALSE, ?)")) {
            insert.setObject(1, id);
            insert.setBytes(2, cover);
            insert.executeUpdate();
        }
    }

    private UUID coverIdOf(UUID bookId) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
                PreparedStatement select = connection.prepareStatement("SELECT cover_id FROM book WHERE id = ?")) {
            select.setObject(1, bookId);
            try (ResultSet row = select.executeQuery()) {
                row.next();
                return row.getObject(1, UUID.class);
            }
        }
    }

    @Test
    void shouldMoveReadableCoversToFilesAndKeepTheRestUntouched() throws Exception {
        LocalCoverFiles localCoverFiles = new LocalCoverFiles(coverDirectory);
        ScaledCoverStorage scaledCoverStorage = new ScaledCoverStorage(new CoverImageProcessor(), localCoverFiles);
        CoverFilesMigration coverFilesMigration = new CoverFilesMigration(scaledCoverStorage);
        flyway("5", coverFilesMigration).migrate();
        UUID withCover = UUID.randomUUID();
        UUID withBrokenCover = UUID.randomUUID();
        UUID withoutCover = UUID.randomUUID();
        insertBook(withCover, png());
        insertBook(withBrokenCover, new byte[] {1, 2, 3});
        insertBook(withoutCover, null);

        flyway("latest", coverFilesMigration).migrate();

        CoverId movedCover = new CoverId(coverIdOf(withCover));
        assertThat(scaledCoverStorage.load(movedCover, CoverVariant.THUMBNAIL)).isPresent();
        assertThat(scaledCoverStorage.load(movedCover, CoverVariant.FULL)).isPresent();
        assertThat(coverIdOf(withBrokenCover)).isNull();
        assertThat(coverIdOf(withoutCover)).isNull();
        assertThat(coverFilesMigration.getDescription()).isEqualTo("move covers to files");
        assertThat(coverFilesMigration.getChecksum()).isNull();
        assertThat(coverFilesMigration.canExecuteInTransaction()).isTrue();
    }
}
