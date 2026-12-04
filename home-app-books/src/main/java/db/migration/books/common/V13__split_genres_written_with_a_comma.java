package db.migration.books.common;

import com.sladamos.book.domain.details.GenreKey;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;

public class V13__split_genres_written_with_a_comma implements JavaMigration {

    private static final Map<String, String> OWNERS_BY_GENRE_LINK =
            Map.of("book_genre", "book_id", "series_genre", "series_id");

    private record StoredGenre(UUID id, String name) {}

    private record GenreLink(String table, String owner) {}

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("13");
    }

    @Override
    public String getDescription() {
        return "split genres written with a comma";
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
        for (StoredGenre joined : genresWithAComma(connection)) {
            List<UUID> parts = new ArrayList<>();
            for (String name : partNamesOf(joined)) {
                parts.add(genreNamed(connection, name));
            }
            for (Map.Entry<String, String> linkAndOwner : OWNERS_BY_GENRE_LINK.entrySet()) {
                GenreLink link = new GenreLink(linkAndOwner.getKey(), linkAndOwner.getValue());
                replaceLinks(connection, link, joined.id(), parts);
            }
            delete(connection, joined.id());
        }
    }

    private List<StoredGenre> genresWithAComma(Connection connection) throws SQLException {
        List<StoredGenre> genres = new ArrayList<>();
        try (Statement select = connection.createStatement();
                ResultSet rows = select.executeQuery("SELECT id, name FROM genre WHERE name LIKE '%,%'")) {
            while (rows.next()) {
                genres.add(new StoredGenre(rows.getObject("id", UUID.class), rows.getString("name")));
            }
        }
        return genres;
    }

    private List<String> partNamesOf(StoredGenre joined) {
        return Arrays.stream(joined.name().split(","))
                .map(String::strip)
                .filter(name -> !new GenreKey(name).isEmpty())
                .distinct()
                .toList();
    }

    private UUID genreNamed(Connection connection, String name) throws SQLException {
        String key = new GenreKey(name).value();
        Optional<UUID> existing = genreWithKey(connection, key);
        if (existing.isPresent()) {
            return existing.get();
        }
        UUID id = UUID.randomUUID();
        try (PreparedStatement insert =
                connection.prepareStatement("INSERT INTO genre (id, name, name_key) VALUES (?, ?, ?)")) {
            insert.setObject(1, id);
            insert.setString(2, name);
            insert.setString(3, key);
            insert.executeUpdate();
        }
        return id;
    }

    private Optional<UUID> genreWithKey(Connection connection, String key) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement("SELECT id FROM genre WHERE name_key = ?")) {
            select.setString(1, key);
            try (ResultSet rows = select.executeQuery()) {
                return rows.next() ? Optional.of(rows.getObject(1, UUID.class)) : Optional.empty();
            }
        }
    }

    private void replaceLinks(Connection connection, GenreLink link, UUID joined, List<UUID> parts)
            throws SQLException {
        for (UUID part : parts) {
            try (PreparedStatement insert = connection.prepareStatement("INSERT INTO " + link.table() + " ("
                    + link.owner() + ", genre_id) SELECT " + link.owner() + ", ? FROM " + link.table()
                    + " WHERE genre_id = ? AND " + link.owner() + " NOT IN (SELECT " + link.owner() + " FROM "
                    + link.table() + " WHERE genre_id = ?)")) {
                insert.setObject(1, part);
                insert.setObject(2, joined);
                insert.setObject(3, part);
                insert.executeUpdate();
            }
        }
        try (PreparedStatement delete =
                connection.prepareStatement("DELETE FROM " + link.table() + " WHERE genre_id = ?")) {
            delete.setObject(1, joined);
            delete.executeUpdate();
        }
    }

    private void delete(Connection connection, UUID genre) throws SQLException {
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM genre WHERE id = ?")) {
            delete.setObject(1, genre);
            delete.executeUpdate();
        }
    }
}
