package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.person.Person;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.person.PersonRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPersonRepository implements PersonRepository {

    private final JdbcClient jdbcClient;

    public JdbcPersonRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Person> all() {
        return jdbcClient
                .sql(
                        "SELECT id, name, active FROM trips.person ORDER BY CASE WHEN id = 'owner' THEN 0 ELSE 1 END, name")
                .query((row, number) ->
                        new Person(new PersonId(row.getString("id")), row.getString("name"), row.getBoolean("active")))
                .list();
    }

    @Override
    public void keepOnly(List<Person> people) {
        jdbcClient.sql("UPDATE trips.person SET active = FALSE").update();
        for (Person person : people) {
            int updated = jdbcClient
                    .sql("UPDATE trips.person SET name = :name, active = TRUE WHERE id = :id")
                    .param("id", person.id().value())
                    .param("name", person.name())
                    .update();
            if (updated == 0) {
                jdbcClient
                        .sql("INSERT INTO trips.person (id, name, active) VALUES (:id, :name, TRUE)")
                        .param("id", person.id().value())
                        .param("name", person.name())
                        .update();
            }
        }
    }
}
