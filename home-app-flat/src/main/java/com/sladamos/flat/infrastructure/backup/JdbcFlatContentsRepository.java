package com.sladamos.flat.infrastructure.backup;

import com.sladamos.flat.application.backup.FlatContents;
import com.sladamos.flat.application.backup.FlatContentsRepository;
import com.sladamos.flat.application.backup.FlatPhotoFiles;
import com.sladamos.flat.domain.exception.FlatRuleViolationException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcFlatContentsRepository implements FlatContentsRepository {

    private static final FlatColumn PHOTO_CONTENT = new FlatColumn("content", "BYTEA");

    private final JdbcClient jdbcClient;

    public JdbcFlatContentsRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public FlatContents current() {
        Map<String, List<Map<String, String>>> tables = new LinkedHashMap<>();
        for (FlatTable table : FlatTable.values()) {
            tables.put(table.key(), rowsOf(table));
        }
        return new FlatContents(tables);
    }

    @Override
    public FlatPhotoFiles photos() {
        Map<String, byte[]> contentById = new HashMap<>();
        jdbcClient.sql("SELECT id, content FROM flat.photo").query(row -> {
            contentById.put(row.getString("id"), row.getBytes("content"));
        });
        return new FlatPhotoFiles(contentById);
    }

    @Override
    public void replace(FlatContents contents, FlatPhotoFiles photos) {
        Map<String, byte[]> contentById = new HashMap<>(photos().contentById());
        contentById.putAll(photos.contentById());
        try {
            clear();
            for (FlatTable table : FlatTable.values()) {
                contents.rowsOf(table.key()).stream()
                        .map(row -> valuesOf(table, row))
                        .map(values -> table == FlatTable.PHOTO ? withContent(values, contentById) : values)
                        .filter(values -> table != FlatTable.PHOTO || values.get(PHOTO_CONTENT) != null)
                        .forEach(values -> insert(table, values));
            }
        } catch (DataAccessException exception) {
            throw new FlatRuleViolationException("flat.backup.format");
        }
    }

    private void clear() {
        List<FlatTable> fromChildren = new ArrayList<>(Arrays.asList(FlatTable.values()));
        Collections.reverse(fromChildren);
        fromChildren.forEach(
                table -> jdbcClient.sql("DELETE FROM " + table.fullName()).update());
    }

    private List<Map<String, String>> rowsOf(FlatTable table) {
        String names = table.columns().stream().map(FlatColumn::name).collect(Collectors.joining(", "));
        String sql = "SELECT " + names + " FROM " + table.fullName() + " ORDER BY " + table.order();
        return jdbcClient
                .sql(sql)
                .query((row, position) -> textsOf(row, table.columns()))
                .list();
    }

    private Map<String, String> textsOf(ResultSet row, List<FlatColumn> columns) throws SQLException {
        Map<String, String> texts = new LinkedHashMap<>();
        for (FlatColumn column : columns) {
            texts.put(column.name(), row.getString(column.name()));
        }
        return texts;
    }

    private Map<FlatColumn, Object> valuesOf(FlatTable table, Map<String, String> row) {
        Map<FlatColumn, Object> values = new LinkedHashMap<>();
        table.columns().forEach(column -> values.put(column, row.get(column.name())));
        return values;
    }

    private Map<FlatColumn, Object> withContent(Map<FlatColumn, Object> photo, Map<String, byte[]> contentById) {
        Map<FlatColumn, Object> values = new LinkedHashMap<>(photo);
        FlatColumn id = FlatTable.PHOTO.columns().getFirst();
        values.put(PHOTO_CONTENT, contentById.get(String.valueOf(photo.get(id))));
        return values;
    }

    private void insert(FlatTable table, Map<FlatColumn, Object> values) {
        String names = values.keySet().stream().map(FlatColumn::name).collect(Collectors.joining(", "));
        String casts = values.keySet().stream()
                .map(column -> "CAST(? AS " + column.type() + ")")
                .collect(Collectors.joining(", "));
        jdbcClient
                .sql("INSERT INTO " + table.fullName() + " (" + names + ") VALUES (" + casts + ")")
                .params(new ArrayList<>(values.values()))
                .update();
    }
}
