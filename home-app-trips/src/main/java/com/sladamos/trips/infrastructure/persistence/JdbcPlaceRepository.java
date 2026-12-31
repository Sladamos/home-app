package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.place.Place;
import com.sladamos.trips.domain.place.PlaceDetails;
import com.sladamos.trips.domain.place.PlaceId;
import com.sladamos.trips.domain.place.PlaceRepository;
import com.sladamos.trips.domain.place.PlaceSpot;
import com.sladamos.trips.domain.place.Wish;
import com.sladamos.trips.domain.place.WishMarks;
import com.sladamos.trips.domain.trip.TripId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcPlaceRepository implements PlaceRepository {

    private static final String COLUMNS = "id, trip_id, name, planned_on, planned_at, note, link, sort_key, version";

    private final JdbcClient jdbcClient;
    private final ChangeParameters changeParameters;

    public JdbcPlaceRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient, ChangeParameters changeParameters) {
        this.jdbcClient = jdbcClient;
        this.changeParameters = changeParameters;
    }

    @Override
    public List<Place> ofTrip(TripId tripId) {
        return jdbcClient
                .sql("SELECT " + COLUMNS + " FROM trips.place WHERE trip_id = :tripId AND trashed_on IS NULL")
                .param("tripId", tripId.value())
                .query((row, number) -> placeOf(row))
                .list();
    }

    @Override
    public Map<TripId, Integer> countsByTrip() {
        Map<TripId, Integer> counts = new HashMap<>();
        jdbcClient
                .sql("SELECT trip_id, COUNT(*) AS places FROM trips.place WHERE trashed_on IS NULL GROUP BY trip_id")
                .query(row -> {
                    counts.put(new TripId(row.getObject("trip_id", UUID.class)), row.getInt("places"));
                });
        return counts;
    }

    @Override
    public Optional<Place> find(PlaceId id) {
        return jdbcClient
                .sql("SELECT p." + COLUMNS.replace(", ", ", p.") + " FROM trips.place p"
                        + " JOIN trips.trip t ON t.id = p.trip_id"
                        + " WHERE p.id = :id AND p.trashed_on IS NULL AND t.trashed_on IS NULL")
                .param("id", id.value())
                .query((row, number) -> placeOf(row))
                .optional();
    }

    @Override
    public void insert(Change<Place> change) {
        jdbcClient
                .sql("INSERT INTO trips.place (id, trip_id, name, planned_on, planned_at, note, link, sort_key,"
                        + " version, changed_by, changed_at) VALUES (:id, :tripId, :name, :plannedOn, :plannedAt,"
                        + " :note, :link, :sortKey, :version, :changedBy, :changedAt)")
                .params(parametersOf(change))
                .update();
    }

    @Override
    public boolean update(Change<Place> change) {
        int updated = jdbcClient
                .sql("UPDATE trips.place SET name = :name, planned_on = :plannedOn, planned_at = :plannedAt,"
                        + " note = :note, link = :link, sort_key = :sortKey, version = :version,"
                        + " changed_by = :changedBy, changed_at = :changedAt"
                        + " WHERE id = :id AND version = :version - 1 AND trashed_on IS NULL")
                .params(parametersOf(change))
                .update();
        return updated == 1;
    }

    @Override
    public List<Wish> wishesOf(TripId tripId) {
        return jdbcClient
                .sql("SELECT w.place_id, w.person_id, w.wants, w.been FROM trips.wish w"
                        + " JOIN trips.place p ON p.id = w.place_id WHERE p.trip_id = :tripId")
                .param("tripId", tripId.value())
                .query((row, number) -> new Wish(
                        new PlaceId(row.getObject("place_id", UUID.class)),
                        new PersonId(row.getString("person_id")),
                        new WishMarks(row.getBoolean("wants"), row.getBoolean("been"))))
                .list();
    }

    @Override
    public void mark(Wish wish) {
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("placeId", wish.placeId().value());
        parameters.put("personId", wish.personId().value());
        parameters.put("wants", wish.marks().wants());
        parameters.put("been", wish.marks().been());
        int updated = jdbcClient
                .sql("UPDATE trips.wish SET wants = :wants, been = :been"
                        + " WHERE place_id = :placeId AND person_id = :personId")
                .params(parameters)
                .update();
        if (updated == 0) {
            jdbcClient
                    .sql("INSERT INTO trips.wish (place_id, person_id, wants, been)"
                            + " VALUES (:placeId, :personId, :wants, :been)")
                    .params(parameters)
                    .update();
        }
    }

    private Map<String, Object> parametersOf(Change<Place> change) {
        Place place = change.value();
        PlaceDetails details = place.details();
        Map<String, Object> parameters = changeParameters.of(change);
        parameters.put("id", place.id().value());
        parameters.put("tripId", place.tripId().value());
        parameters.put("name", details.name().value());
        parameters.put("plannedOn", place.spot().day().orElse(null));
        parameters.put("plannedAt", details.time().orElse(null));
        parameters.put("note", details.note().value());
        parameters.put("link", details.link().value());
        parameters.put("sortKey", place.spot().sortKey());
        parameters.put("version", place.version().value());
        return parameters;
    }

    private Place placeOf(ResultSet row) throws SQLException {
        PlaceDetails details = new PlaceDetails(
                new TripText(row.getString("name")),
                Optional.ofNullable(row.getObject("planned_at", LocalTime.class)),
                new TripText(row.getString("note")),
                new TripLink(row.getString("link")));
        PlaceSpot spot = new PlaceSpot(
                Optional.ofNullable(row.getObject("planned_on", LocalDate.class)), row.getDouble("sort_key"));
        return new Place(
                new PlaceId(row.getObject("id", UUID.class)),
                new TripId(row.getObject("trip_id", UUID.class)),
                details,
                spot,
                new Version(row.getInt("version")));
    }
}
