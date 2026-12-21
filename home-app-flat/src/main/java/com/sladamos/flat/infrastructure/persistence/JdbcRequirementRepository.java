package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.requirement.Criterion;
import com.sladamos.flat.domain.requirement.Requirement;
import com.sladamos.flat.domain.requirement.RequirementRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcRequirementRepository implements RequirementRepository {

    private final JdbcClient jdbcClient;

    public JdbcRequirementRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Requirement> all() {
        return jdbcClient
                .sql("SELECT criterion, weight, required, limit_value FROM flat.requirement")
                .query((row, position) -> requirementOf(row))
                .list();
    }

    @Override
    public void save(Requirement requirement) {
        jdbcClient
                .sql("UPDATE flat.requirement SET weight = :weight, required = :required, limit_value = :limit"
                        + " WHERE criterion = :criterion")
                .param("criterion", requirement.criterion().name())
                .param("weight", requirement.weight())
                .param("required", requirement.required())
                .param("limit", requirement.limit().orElse(null))
                .update();
    }

    private Requirement requirementOf(ResultSet row) throws SQLException {
        Criterion criterion = Criterion.valueOf(row.getString("criterion"));
        Optional<Integer> limit = Optional.ofNullable(row.getObject("limit_value", Integer.class));
        return new Requirement(criterion, row.getInt("weight"), row.getBoolean("required"), limit);
    }
}
