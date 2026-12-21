package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.visit.VisitAnswer;
import com.sladamos.flat.domain.visit.VisitCheck;
import com.sladamos.flat.domain.visit.VisitCheckId;
import com.sladamos.flat.domain.visit.VisitCheckRepository;
import com.sladamos.flat.domain.visit.VisitQuestion;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcVisitCheckRepository implements VisitCheckRepository {

    private final JdbcClient jdbcClient;

    public JdbcVisitCheckRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<VisitCheck> all() {
        return jdbcClient
                .sql("SELECT flat_id, checked, answer FROM flat.visit_check")
                .query((row, position) -> checkOf(row))
                .list();
    }

    @Override
    public void save(VisitCheck check) {
        remove(check.id());
        jdbcClient
                .sql("INSERT INTO flat.visit_check (flat_id, checked, answer) VALUES (:flat, :checked, :answer)")
                .param("flat", check.id().flatId().value())
                .param("checked", check.id().question().name())
                .param("answer", check.answer().name())
                .update();
    }

    @Override
    public void remove(VisitCheckId id) {
        jdbcClient
                .sql("DELETE FROM flat.visit_check WHERE flat_id = :flat AND checked = :checked")
                .param("flat", id.flatId().value())
                .param("checked", id.question().name())
                .update();
    }

    private VisitCheck checkOf(ResultSet row) throws SQLException {
        FlatId flatId = new FlatId(row.getObject("flat_id", UUID.class));
        VisitQuestion question = VisitQuestion.valueOf(row.getString("checked"));
        VisitAnswer answer = VisitAnswer.valueOf(row.getString("answer"));
        return new VisitCheck(new VisitCheckId(flatId, question), answer);
    }
}
