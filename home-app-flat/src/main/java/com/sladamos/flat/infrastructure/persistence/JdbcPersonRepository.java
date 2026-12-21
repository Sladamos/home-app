package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.person.NamedPerson;
import com.sladamos.flat.domain.person.Person;
import com.sladamos.flat.domain.person.PersonName;
import com.sladamos.flat.domain.person.PersonRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPersonRepository implements PersonRepository {

    private final JdbcClient jdbcClient;

    public JdbcPersonRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<NamedPerson> all() {
        return jdbcClient
                .sql("SELECT role, name FROM flat.person")
                .query((row, position) -> {
                    Person person = Person.valueOf(row.getString("role"));
                    return new NamedPerson(person, new PersonName(row.getString("name")));
                })
                .list();
    }

    @Override
    public void save(NamedPerson named) {
        jdbcClient
                .sql("DELETE FROM flat.person WHERE role = :role")
                .param("role", named.person().name())
                .update();
        jdbcClient
                .sql("INSERT INTO flat.person (role, name) VALUES (:role, :name)")
                .param("role", named.person().name())
                .param("name", named.name().value())
                .update();
    }
}
