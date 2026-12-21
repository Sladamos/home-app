package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.plan.FlatPlan;
import com.sladamos.flat.domain.plan.FlatPlanLayout;
import com.sladamos.flat.domain.plan.FlatPlanRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.json.JsonMapper;

@Repository
public class JdbcFlatPlanRepository implements FlatPlanRepository {

    private final JdbcClient jdbcClient;
    private final JsonMapper jsonMapper;

    public JdbcFlatPlanRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient, JsonMapper jsonMapper) {
        this.jdbcClient = jdbcClient;
        this.jsonMapper = jsonMapper;
    }

    @Override
    public List<FlatId> plannedFlats() {
        return jdbcClient
                .sql("SELECT flat_id FROM flat.plan")
                .query((row, position) -> new FlatId(row.getObject("flat_id", UUID.class)))
                .list();
    }

    @Override
    public Optional<FlatPlan> findByFlat(FlatId flatId) {
        return jdbcClient
                .sql("SELECT revision, layout FROM flat.plan WHERE flat_id = :flat")
                .param("flat", flatId.value())
                .query((row, position) -> {
                    FlatPlanLayout layout = jsonMapper.readValue(row.getString("layout"), FlatPlanLayout.class);
                    return new FlatPlan(flatId, row.getInt("revision"), layout);
                })
                .optional();
    }

    @Override
    public void save(FlatPlan plan) {
        Map<String, Object> parameters = Map.of(
                "flat", plan.flatId().value(),
                "revision", plan.revision(),
                "layout", jsonMapper.writeValueAsString(plan.layout()));
        int updated = jdbcClient
                .sql("UPDATE flat.plan SET revision = :revision, layout = :layout WHERE flat_id = :flat")
                .params(parameters)
                .update();
        if (updated == 0) {
            jdbcClient
                    .sql("INSERT INTO flat.plan (flat_id, revision, layout) VALUES (:flat, :revision, :layout)")
                    .params(parameters)
                    .update();
        }
    }
}
