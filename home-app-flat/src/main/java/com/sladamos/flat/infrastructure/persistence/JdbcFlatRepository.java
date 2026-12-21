package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.exception.FlatNotFoundException;
import com.sladamos.flat.domain.flat.Flat;
import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.flat.FlatRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcFlatRepository implements FlatRepository {

    private static final String UPDATE =
            """
            UPDATE flat.flat SET name = :name, link = :link, contact = :contact, notes = :notes, rent = :rent,
                administration = :administration, utilities = :utilities, deposit = :deposit,
                commission = :commission, size = :size, rooms = :rooms, floor = :floor,
                commute_minutes = :commute_minutes, amenities = :amenities, bright = :bright, quiet = :quiet,
                kitchen = :kitchen, status = :status, visit_at = :visit_at, trashed_on = :trashed_on
            WHERE id = :id
            """;

    private static final String INSERT =
            """
            INSERT INTO flat.flat (id, name, link, contact, notes, rent, administration, utilities, deposit,
                commission, size, rooms, floor, commute_minutes, amenities, bright, quiet, kitchen, status,
                visit_at, trashed_on)
            VALUES (:id, :name, :link, :contact, :notes, :rent, :administration, :utilities, :deposit,
                :commission, :size, :rooms, :floor, :commute_minutes, :amenities, :bright, :quiet, :kitchen,
                :status, :visit_at, :trashed_on)
            """;

    private final JdbcClient jdbcClient;
    private final FlatRowMapper flatRowMapper;

    public JdbcFlatRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient, FlatRowMapper flatRowMapper) {
        this.jdbcClient = jdbcClient;
        this.flatRowMapper = flatRowMapper;
    }

    @Override
    public List<Flat> keptFromNewest() {
        return jdbcClient
                .sql("SELECT * FROM flat.flat WHERE trashed_on IS NULL ORDER BY entry_number DESC")
                .query(flatRowMapper)
                .list();
    }

    @Override
    public List<Flat> trashed() {
        return jdbcClient
                .sql("SELECT * FROM flat.flat WHERE trashed_on IS NOT NULL ORDER BY trashed_on DESC, entry_number DESC")
                .query(flatRowMapper)
                .list();
    }

    @Override
    public Optional<Flat> findById(FlatId id) {
        return jdbcClient
                .sql("SELECT * FROM flat.flat WHERE id = :id")
                .param("id", id.value())
                .query(flatRowMapper)
                .optional();
    }

    @Override
    public Flat get(FlatId id) {
        return findById(id).orElseThrow(() -> new FlatNotFoundException("flat.notFound"));
    }

    @Override
    public void save(Flat flat) {
        Map<String, Object> parameters = flatRowMapper.parametersOf(flat);
        int updated = jdbcClient.sql(UPDATE).params(parameters).update();
        if (updated == 0) {
            jdbcClient.sql(INSERT).params(parameters).update();
        }
    }

    @Override
    public void remove(FlatId id) {
        jdbcClient
                .sql("DELETE FROM flat.flat WHERE id = :id")
                .param("id", id.value())
                .update();
    }
}
