package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripLink;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.stay.Stay;
import com.sladamos.trips.domain.stay.StayAddress;
import com.sladamos.trips.domain.stay.StayDetails;
import com.sladamos.trips.domain.stay.StayId;
import com.sladamos.trips.domain.stay.StayPrice;
import com.sladamos.trips.domain.stay.StayRepository;
import com.sladamos.trips.domain.trip.TripDates;
import com.sladamos.trips.domain.trip.TripId;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcStayRepository implements StayRepository {

    private static final String COLUMNS =
            "s.id, s.trip_id, s.name, s.starts_on, s.ends_on, s.check_in, s.price, s.booked, s.address, s.link,"
                    + " s.note, s.version";

    private final JdbcClient jdbcClient;
    private final ChangeParameters changeParameters;

    public JdbcStayRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient, ChangeParameters changeParameters) {
        this.jdbcClient = jdbcClient;
        this.changeParameters = changeParameters;
    }

    @Override
    public List<Stay> ofTrip(TripId tripId) {
        return jdbcClient
                .sql("SELECT " + COLUMNS + " FROM trips.stay s WHERE s.trip_id = :tripId AND s.trashed_on IS NULL")
                .param("tripId", tripId.value())
                .query((row, number) -> stayOf(row))
                .list();
    }

    @Override
    public Optional<Stay> find(StayId id) {
        return jdbcClient
                .sql("SELECT " + COLUMNS + " FROM trips.stay s JOIN trips.trip t ON t.id = s.trip_id"
                        + " WHERE s.id = :id AND s.trashed_on IS NULL AND t.trashed_on IS NULL")
                .param("id", id.value())
                .query((row, number) -> stayOf(row))
                .optional();
    }

    @Override
    public void insert(Change<Stay> change) {
        jdbcClient
                .sql("INSERT INTO trips.stay (id, trip_id, name, starts_on, ends_on, check_in, price, booked, address,"
                        + " link, note, version, changed_by, changed_at) VALUES (:id, :tripId, :name, :startsOn,"
                        + " :endsOn, :checkIn, :price, :booked, :address, :link, :note, :version, :changedBy,"
                        + " :changedAt)")
                .params(parametersOf(change))
                .update();
    }

    @Override
    public boolean update(Change<Stay> change) {
        int updated = jdbcClient
                .sql("UPDATE trips.stay SET name = :name, starts_on = :startsOn, ends_on = :endsOn,"
                        + " check_in = :checkIn, price = :price, booked = :booked, address = :address, link = :link,"
                        + " note = :note, version = :version, changed_by = :changedBy, changed_at = :changedAt"
                        + " WHERE id = :id AND version = :version - 1 AND trashed_on IS NULL")
                .params(parametersOf(change))
                .update();
        return updated == 1;
    }

    private Map<String, Object> parametersOf(Change<Stay> change) {
        Stay stay = change.value();
        StayDetails details = stay.details();
        Map<String, Object> parameters = changeParameters.of(change);
        parameters.put("id", stay.id().value());
        parameters.put("tripId", stay.tripId().value());
        parameters.put("name", details.name().value());
        parameters.put("startsOn", details.dates().startsOn().orElse(null));
        parameters.put("endsOn", details.dates().endsOn().orElse(null));
        parameters.put("checkIn", details.checkIn().orElse(null));
        parameters.put("price", details.price().map(StayPrice::grosze).orElse(null));
        parameters.put("booked", details.booked());
        parameters.put("address", details.address().street().value());
        parameters.put("link", details.address().link().value());
        parameters.put("note", details.note().value());
        parameters.put("version", stay.version().value());
        return parameters;
    }

    private Stay stayOf(ResultSet row) throws SQLException {
        TripDates dates = new TripDates(
                Optional.ofNullable(row.getObject("starts_on", LocalDate.class)),
                Optional.ofNullable(row.getObject("ends_on", LocalDate.class)));
        Optional<StayPrice> price =
                Optional.ofNullable(row.getObject("price", Long.class)).map(StayPrice::new);
        StayAddress address =
                new StayAddress(new TripText(row.getString("address")), new TripLink(row.getString("link")));
        StayDetails details = new StayDetails(
                new TripText(row.getString("name")),
                dates,
                Optional.ofNullable(row.getObject("check_in", LocalTime.class)),
                price,
                row.getBoolean("booked"),
                address,
                new TripText(row.getString("note")));
        return new Stay(
                new StayId(row.getObject("id", UUID.class)),
                new TripId(row.getObject("trip_id", UUID.class)),
                details,
                new Version(row.getInt("version")));
    }
}
