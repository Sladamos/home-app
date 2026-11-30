package db.migration.books.common;

import com.sladamos.book.domain.details.NameKey;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;

public class V4__author_and_genre_name_keys implements JavaMigration {

    private static final List<String> TABLES = List.of("author", "genre");

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("4");
    }

    @Override
    public String getDescription() {
        return "author and genre name keys";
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
        for (String table : TABLES) {
            addNameKey(connection, table);
        }
    }

    private void addNameKey(Connection connection, String table) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE " + table + " ADD COLUMN name_key VARCHAR(255)");
        }
        try (Statement select = connection.createStatement();
                ResultSet rows = select.executeQuery("SELECT id, name FROM " + table);
                PreparedStatement update =
                        connection.prepareStatement("UPDATE " + table + " SET name_key = ? WHERE id = ?")) {
            while (rows.next()) {
                update.setString(1, new NameKey(rows.getString("name")).value());
                update.setObject(2, rows.getObject("id", UUID.class));
                update.executeUpdate();
            }
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE " + table + " ALTER COLUMN name_key SET NOT NULL");
            statement.execute("ALTER TABLE " + table + " ADD CONSTRAINT uk_" + table + "_name_key UNIQUE (name_key)");
        }
    }
}
