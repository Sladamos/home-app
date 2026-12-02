package db.migration.books.common;

import com.sladamos.book.domain.details.GenreKey;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.api.MigrationVersion;
import org.flywaydb.core.api.migration.Context;
import org.flywaydb.core.api.migration.JavaMigration;

public class V12__genre_keys_ignore_punctuation implements JavaMigration {

    private static final Map<String, String> OWNERS_BY_GENRE_LINK =
            Map.of("book_genre", "book_id", "series_genre", "series_id");

    private record StoredGenre(UUID id, String name, long uses) {}

    private record Duplicate(UUID genre, UUID keptGenre) {}

    @Override
    public MigrationVersion getVersion() {
        return MigrationVersion.fromVersion("12");
    }

    @Override
    public String getDescription() {
        return "genre keys ignore punctuation";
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
        Map<String, List<StoredGenre>> genresByKey = genresByNewKey(connection);
        for (List<StoredGenre> sameGenres : genresByKey.values()) {
            mergeIntoMostUsed(connection, sameGenres);
        }
        for (Map.Entry<String, List<StoredGenre>> genres : genresByKey.entrySet()) {
            StoredGenre kept = mostUsed(genres.getValue());
            updateKey(connection, kept.id(), genres.getKey());
        }
    }

    private Map<String, List<StoredGenre>> genresByNewKey(Connection connection) throws SQLException {
        Map<UUID, Long> uses = usesOfGenres(connection);
        Map<String, List<StoredGenre>> genresByKey = new LinkedHashMap<>();
        try (Statement select = connection.createStatement();
                ResultSet rows = select.executeQuery("SELECT id, name FROM genre ORDER BY name")) {
            while (rows.next()) {
                UUID id = rows.getObject("id", UUID.class);
                String name = rows.getString("name");
                StoredGenre genre = new StoredGenre(id, name, uses.getOrDefault(id, 0L));
                String key = new GenreKey(name).value();
                genresByKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(genre);
            }
        }
        return genresByKey;
    }

    private Map<UUID, Long> usesOfGenres(Connection connection) throws SQLException {
        Map<UUID, Long> uses = new HashMap<>();
        for (String link : OWNERS_BY_GENRE_LINK.keySet()) {
            try (Statement select = connection.createStatement();
                    ResultSet rows =
                            select.executeQuery("SELECT genre_id, COUNT(*) FROM " + link + " GROUP BY genre_id")) {
                while (rows.next()) {
                    uses.merge(rows.getObject(1, UUID.class), rows.getLong(2), Long::sum);
                }
            }
        }
        return uses;
    }

    private StoredGenre mostUsed(List<StoredGenre> sameGenres) {
        return sameGenres.stream()
                .max(Comparator.comparingLong(StoredGenre::uses)
                        .thenComparing(StoredGenre::name, Comparator.reverseOrder()))
                .orElseThrow();
    }

    private void mergeIntoMostUsed(Connection connection, List<StoredGenre> sameGenres) throws SQLException {
        StoredGenre kept = mostUsed(sameGenres);
        for (StoredGenre genre : sameGenres) {
            if (!genre.id().equals(kept.id())) {
                merge(connection, new Duplicate(genre.id(), kept.id()));
            }
        }
    }

    private void merge(Connection connection, Duplicate duplicate) throws SQLException {
        for (Map.Entry<String, String> linkAndOwner : OWNERS_BY_GENRE_LINK.entrySet()) {
            String link = linkAndOwner.getKey();
            String owner = linkAndOwner.getValue();
            try (PreparedStatement delete = connection.prepareStatement("DELETE FROM " + link
                            + " WHERE genre_id = ? AND " + owner + " IN (SELECT " + owner + " FROM " + link
                            + " WHERE genre_id = ?)");
                    PreparedStatement update =
                            connection.prepareStatement("UPDATE " + link + " SET genre_id = ? WHERE genre_id = ?")) {
                delete.setObject(1, duplicate.genre());
                delete.setObject(2, duplicate.keptGenre());
                delete.executeUpdate();
                update.setObject(1, duplicate.keptGenre());
                update.setObject(2, duplicate.genre());
                update.executeUpdate();
            }
        }
        try (PreparedStatement delete = connection.prepareStatement("DELETE FROM genre WHERE id = ?")) {
            delete.setObject(1, duplicate.genre());
            delete.executeUpdate();
        }
    }

    private void updateKey(Connection connection, UUID genre, String key) throws SQLException {
        try (PreparedStatement update = connection.prepareStatement("UPDATE genre SET name_key = ? WHERE id = ?")) {
            update.setString(1, key);
            update.setObject(2, genre);
            update.executeUpdate();
        }
    }
}
