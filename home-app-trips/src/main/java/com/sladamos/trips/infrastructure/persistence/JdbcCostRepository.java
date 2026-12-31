package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.TripText;
import com.sladamos.trips.domain.Version;
import com.sladamos.trips.domain.cost.Cost;
import com.sladamos.trips.domain.cost.CostDetails;
import com.sladamos.trips.domain.cost.CostId;
import com.sladamos.trips.domain.cost.CostRepository;
import com.sladamos.trips.domain.cost.CurrencyCode;
import com.sladamos.trips.domain.cost.ExchangeRate;
import com.sladamos.trips.domain.cost.Money;
import com.sladamos.trips.domain.person.PersonId;
import com.sladamos.trips.domain.trip.TripId;
import java.math.BigDecimal;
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
public class JdbcCostRepository implements CostRepository {

    private static final String COLUMNS =
            "c.id, c.trip_id, c.name, c.amount, c.currency, c.rate, c.rate_on, c.paid_by, c.version";

    private static final String LIVE = " FROM trips.cost c JOIN trips.trip t ON t.id = c.trip_id"
            + " WHERE c.trashed_on IS NULL AND t.trashed_on IS NULL";

    private final JdbcClient jdbcClient;
    private final ChangeParameters changeParameters;

    public JdbcCostRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient, ChangeParameters changeParameters) {
        this.jdbcClient = jdbcClient;
        this.changeParameters = changeParameters;
    }

    @Override
    public List<Cost> ofTrip(TripId tripId) {
        return jdbcClient
                .sql("SELECT " + COLUMNS + LIVE + " AND c.trip_id = :tripId ORDER BY c.changed_at, c.id")
                .param("tripId", tripId.value())
                .query((row, number) -> costOf(row))
                .list();
    }

    @Override
    public List<Cost> ofLiveTrips() {
        return jdbcClient
                .sql("SELECT " + COLUMNS + LIVE)
                .query((row, number) -> costOf(row))
                .list();
    }

    @Override
    public Optional<Cost> find(CostId id) {
        return jdbcClient
                .sql("SELECT " + COLUMNS + LIVE + " AND c.id = :id")
                .param("id", id.value())
                .query((row, number) -> costOf(row))
                .optional();
    }

    @Override
    public void insert(Change<Cost> change) {
        jdbcClient
                .sql("INSERT INTO trips.cost (id, trip_id, name, amount, currency, rate, rate_on, paid_by, version,"
                        + " changed_by, changed_at) VALUES (:id, :tripId, :name, :amount, :currency, :rate, :rateOn,"
                        + " :paidBy, :version, :changedBy, :changedAt)")
                .params(parametersOf(change))
                .update();
    }

    @Override
    public boolean update(Change<Cost> change) {
        int updated = jdbcClient
                .sql("UPDATE trips.cost SET name = :name, amount = :amount, currency = :currency, rate = :rate,"
                        + " rate_on = :rateOn, paid_by = :paidBy, version = :version, changed_by = :changedBy,"
                        + " changed_at = :changedAt WHERE id = :id AND version = :version - 1 AND trashed_on IS NULL")
                .params(parametersOf(change))
                .update();
        return updated == 1;
    }

    private Map<String, Object> parametersOf(Change<Cost> change) {
        Cost cost = change.value();
        CostDetails details = cost.details();
        Map<String, Object> parameters = changeParameters.of(change);
        parameters.put("id", cost.id().value());
        parameters.put("tripId", cost.tripId().value());
        parameters.put("name", details.name().value());
        parameters.put("amount", details.money().hundredths());
        parameters.put("currency", details.money().currency().value());
        parameters.put("rate", cost.rate().zloty());
        parameters.put("rateOn", cost.rate().on().orElse(null));
        parameters.put("paidBy", details.paidBy().map(PersonId::value).orElse(null));
        parameters.put("version", cost.version().value());
        return parameters;
    }

    private Cost costOf(ResultSet row) throws SQLException {
        Money money = new Money(row.getLong("amount"), new CurrencyCode(row.getString("currency")));
        Optional<PersonId> paidBy =
                Optional.ofNullable(row.getString("paid_by")).map(PersonId::new);
        CostDetails details = new CostDetails(new TripText(row.getString("name")), money, paidBy);
        ExchangeRate rate = new ExchangeRate(
                row.getObject("rate", BigDecimal.class),
                Optional.ofNullable(row.getObject("rate_on", LocalDate.class)));
        return new Cost(
                new CostId(row.getObject("id", UUID.class)),
                new TripId(row.getObject("trip_id", UUID.class)),
                details,
                rate,
                new Version(row.getInt("version")));
    }
}
