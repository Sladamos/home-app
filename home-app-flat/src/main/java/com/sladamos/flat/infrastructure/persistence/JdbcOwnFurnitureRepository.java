package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.plan.FurnitureSize;
import com.sladamos.flat.domain.plan.OwnFurniture;
import com.sladamos.flat.domain.plan.OwnFurnitureRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcOwnFurnitureRepository implements OwnFurnitureRepository {

    private final JdbcClient jdbcClient;

    public JdbcOwnFurnitureRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<OwnFurniture> fromNewest() {
        return jdbcClient
                .sql("SELECT * FROM flat.own_furniture ORDER BY entry_number DESC")
                .query((row, position) -> furnitureOf(row))
                .list();
    }

    @Override
    public boolean exists(UUID id) {
        return jdbcClient
                .sql("SELECT id FROM flat.own_furniture WHERE id = :id")
                .param("id", id)
                .query(UUID.class)
                .optional()
                .isPresent();
    }

    @Override
    public void save(OwnFurniture furniture) {
        FurnitureSize size = furniture.size();
        Map<String, Object> parameters = Map.of(
                "id", furniture.id(),
                "name", furniture.name(),
                "look", furniture.look(),
                "color", furniture.color(),
                "width", size.width(),
                "depth", size.depth(),
                "height", size.height());
        int updated = jdbcClient
                .sql("UPDATE flat.own_furniture SET name = :name, look = :look, color = :color, width = :width,"
                        + " depth = :depth, height = :height WHERE id = :id")
                .params(parameters)
                .update();
        if (updated == 0) {
            jdbcClient
                    .sql("INSERT INTO flat.own_furniture (id, name, look, color, width, depth, height)"
                            + " VALUES (:id, :name, :look, :color, :width, :depth, :height)")
                    .params(parameters)
                    .update();
        }
    }

    @Override
    public void remove(UUID id) {
        jdbcClient
                .sql("DELETE FROM flat.own_furniture WHERE id = :id")
                .param("id", id)
                .update();
    }

    private OwnFurniture furnitureOf(ResultSet row) throws SQLException {
        FurnitureSize size = new FurnitureSize(row.getInt("width"), row.getInt("depth"), row.getInt("height"));
        return new OwnFurniture(
                row.getObject("id", UUID.class),
                row.getString("name"),
                row.getString("look"),
                row.getString("color"),
                size);
    }
}
