package com.sladamos.book.infrastructure.cover;

import com.sladamos.book.domain.cover.CoverId;
import com.sladamos.book.domain.cover.CoverStorage;
import com.sladamos.book.domain.exception.InvalidValueException;
import java.sql.Blob;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CoverFilesMigration implements JavaMigration {

    private static final Logger log = LoggerFactory.getLogger(CoverFilesMigration.class);

    private final CoverStorage coverStorage;

    public CoverFilesMigration(CoverStorage coverStorage) {
        this.coverStorage = coverStorage;
    }

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("6");
    }

    @Override
    public String getDescription() {
        return "move covers to files";
    }

    @Override
    public Integer getChecksum() {
        return null;
    }

    @Override
    public boolean canExecuteInTransaction() {
        return true;
    }

    @Override
    public void migrate(Context context) throws SQLException {
        Connection connection = context.getConnection();
        Map<UUID, byte[]> covers = coversOf(connection);
        try (PreparedStatement update = connection.prepareStatement("UPDATE book SET cover_id = ? WHERE id = ?")) {
            for (Map.Entry<UUID, byte[]> cover : covers.entrySet()) {
                try {
                    CoverId coverId = coverStorage.store(cover.getValue());
                    update.setObject(1, coverId.value());
                    update.setObject(2, cover.getKey());
                    update.executeUpdate();
                } catch (InvalidValueException exception) {
                    log.warn(
                            "Cover of book [id: {}] is not a readable image and stays in the database", cover.getKey());
                }
            }
        }
    }

    private Map<UUID, byte[]> coversOf(Connection connection) throws SQLException {
        Map<UUID, byte[]> covers = new LinkedHashMap<>();
        try (PreparedStatement select = connection.prepareStatement(
                        "SELECT id, cover_image FROM book WHERE cover_image IS NOT NULL AND cover_id IS NULL");
                ResultSet rows = select.executeQuery()) {
            while (rows.next()) {
                Blob image = rows.getBlob("cover_image");
                covers.put(rows.getObject("id", UUID.class), image.getBytes(1, (int) image.length()));
            }
        }
        return covers;
    }
}
