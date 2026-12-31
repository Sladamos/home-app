package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.trip.Trip;
import com.sladamos.trips.domain.trip.TripDates;
import com.sladamos.trips.domain.trip.TripDetails;
import com.sladamos.trips.domain.trip.TripId;
import com.sladamos.trips.domain.trip.TripRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcTripRepository implements TripRepository {

    private static final String COLUMNS = "id, place, starts_on, ends_on, note, version";

    private final JdbcClient jdbcClient;
    private final ChangeParameters changeParameters;

    public JdbcTripRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient, ChangeParameters changeParameters) {
        this.jdbcClient = jdbcClient;
        this.changeParameters = changeParameters;
    }

    @Override
    public List<Trip> all() {
        return jdbcClient
                .sql("SELECT " + COLUMNS + " FROM trips.trip WHERE trashed_on IS NULL")
                .query((row, number) -> tripOf(row))
                .list();
    }

    @Override
    public Optional<Trip> find(TripId id) {
        return jdbcClient
                .sql("SELECT " + COLUMNS + " FROM trips.trip WHERE id = :id AND trashed_on IS NULL")
                .param("id", id.value())
                .query((row, number) -> tripOf(row))
                .optional();
    }

    @Override
    public void insert(Change<Trip> change) {
        jdbcClient
                .sql("INSERT INTO trips.trip (id, place, starts_on, ends_on, note, version, changed_by, changed_at)"
                        + " VALUES (:id, :place, :startsOn, :endsOn, :note, :version, :changedBy, :changedAt)")
                .params(parametersOf(change))
                .update();
    }

    @Override
    public boolean update(Change<Trip> change) {
        int updated = jdbcClient
                .sql("UPDATE trips.trip SET place = :place, starts_on = :startsOn, ends_on = :endsOn, note = :note,"
                        + " version = :version, changed_by = :changedBy, changed_at = :changedAt"
                        + " WHERE id = :id AND version = :version - 1 AND trashed_on IS NULL")
                .params(parametersOf(change))
                .update();
        return updated == 1;
    }

    private Map<String, Object> parametersOf(Change<Trip> change) {
        Trip trip = change.value();
        TripDetails details = trip.details();
        Map<String, Object> parameters = changeParameters.of(change);
        parameters.put("id", trip.id().value());
        parameters.put("place", details.place().value());
        parameters.put("startsOn", details.dates().startsOn().orElse(null));
        parameters.put("endsOn", details.dates().endsOn().orElse(null));
        parameters.put("note", details.note().value());
        parameters.put("version", trip.version().value());
        return parameters;
    }

    private Trip tripOf(ResultSet row) throws SQLException {
        TripDates dates = new TripDates(
                Optional.ofNullable(row.getObject("starts_on", LocalDate.class)),
                Optional.ofNullable(row.getObject("ends_on", LocalDate.class)));
        TripDetails details =
                new TripDetails(new TripText(row.getString("place")), dates, new TripText(row.getString("note")));
        TripId id = new TripId(row.getObject("id", UUID.class));
        return new Trip(id, details, new Version(row.getInt("version")));
    }
}
