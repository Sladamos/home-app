package com.sladamos.flat.infrastructure.persistence;

import com.sladamos.flat.domain.flat.FlatId;
import com.sladamos.flat.domain.person.Person;
import com.sladamos.flat.domain.rating.Rating;
import com.sladamos.flat.domain.rating.RatingRepository;
import com.sladamos.flat.domain.rating.Stars;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcRatingRepository implements RatingRepository {

    private final JdbcClient jdbcClient;

    public JdbcRatingRepository(@Qualifier("flatJdbcClient") JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Rating> all() {
        return jdbcClient
                .sql("SELECT flat_id, person, stars FROM flat.rating")
                .query((row, position) -> ratingOf(row))
                .list();
    }

    @Override
    public void save(Rating rating) {
        Map<String, Object> parameters = Map.of(
                "flat", rating.flatId().value(),
                "person", rating.person().name(),
                "stars", rating.stars().value());
        int updated = jdbcClient
                .sql("UPDATE flat.rating SET stars = :stars WHERE flat_id = :flat AND person = :person")
                .params(parameters)
                .update();
        if (updated == 0) {
            jdbcClient
                    .sql("INSERT INTO flat.rating (flat_id, person, stars) VALUES (:flat, :person, :stars)")
                    .params(parameters)
                    .update();
        }
    }

    private Rating ratingOf(ResultSet row) throws SQLException {
        FlatId flatId = new FlatId(row.getObject("flat_id", UUID.class));
        Person person = Person.valueOf(row.getString("person"));
        return new Rating(flatId, person, new Stars(row.getInt("stars")));
    }
}
