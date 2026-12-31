package com.sladamos.trips.infrastructure.backup;

import com.sladamos.trips.application.backup.TripsContents;
import com.sladamos.trips.application.backup.TripsContentsRepository;
import com.sladamos.trips.domain.exception.TripsRuleViolationException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcTripsContentsRepository implements TripsContentsRepository {

    private final JdbcClient jdbcClient;

    public JdbcTripsContentsRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public TripsContents current() {
        Map<String, List<Map<String, String>>> tables = new LinkedHashMap<>();
        for (TripsTable table : TripsTable.values()) {
            tables.put(table.key(), rowsOf(table));
        }
        return new TripsContents(tables);
    }

    @Override
    public void replace(TripsContents contents) {
        try {
            clear();
            for (TripsTable table : TripsTable.values()) {
                contents.rowsOf(table.key()).stream()
                        .map(row -> valuesOf(table, row))
                        .forEach(values -> insert(table, values));
            }
        } catch (DataAccessException exception) {
            throw new TripsRuleViolationException("trips.backup.format");
        }
    }

    private void clear() {
        List<TripsTable> fromChildren = new ArrayList<>(Arrays.asList(TripsTable.values()));
        Collections.reverse(fromChildren);
        fromChildren.forEach(
                table -> jdbcClient.sql("DELETE FROM " + table.fullName()).update());
    }

    private List<Map<String, String>> rowsOf(TripsTable table) {
        String names = table.columns().stream().map(TripsColumn::name).collect(Collectors.joining(", "));
        String sql = "SELECT " + names + " FROM " + table.fullName() + " ORDER BY " + table.order();
        return jdbcClient
                .sql(sql)
                .query((row, position) -> textsOf(row, table.columns()))
                .list();
    }

    private Map<String, String> textsOf(ResultSet row, List<TripsColumn> columns) throws SQLException {
        Map<String, String> texts = new LinkedHashMap<>();
        for (TripsColumn column : columns) {
            texts.put(column.name(), textOf(row, column));
        }
        return texts;
    }

    private String textOf(ResultSet row, TripsColumn column) throws SQLException {
        if (!column.type().startsWith("TIMESTAMP")) {
            return row.getString(column.name());
        }
        OffsetDateTime moment = row.getObject(column.name(), OffsetDateTime.class);
        return moment == null ? null : moment.toInstant().toString();
    }

    private Map<TripsColumn, Object> valuesOf(TripsTable table, Map<String, String> row) {
        Map<TripsColumn, Object> values = new LinkedHashMap<>();
        table.columns().forEach(column -> values.put(column, row.get(column.name())));
        return values;
    }

    private void insert(TripsTable table, Map<TripsColumn, Object> values) {
        String names = values.keySet().stream().map(TripsColumn::name).collect(Collectors.joining(", "));
        String casts = values.keySet().stream()
                .map(column -> "CAST(? AS " + column.type() + ")")
                .collect(Collectors.joining(", "));
        jdbcClient
                .sql("INSERT INTO " + table.fullName() + " (" + names + ") VALUES (" + casts + ")")
                .params(new ArrayList<>(values.values()))
                .update();
    }
}
