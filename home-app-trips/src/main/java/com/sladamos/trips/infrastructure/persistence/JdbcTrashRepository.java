package com.sladamos.trips.infrastructure.persistence;

import com.sladamos.trips.domain.Change;
import com.sladamos.trips.domain.trash.TrashItem;
import com.sladamos.trips.domain.trash.TrashKind;
import com.sladamos.trips.domain.trash.TrashRepository;
import com.sladamos.trips.domain.trash.TrashedEntry;
import com.sladamos.trips.domain.trash.TrashedEntry.TrashedTrip;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcTrashRepository implements TrashRepository {

    private static final Map<TrashKind, String> TABLES = Map.of(
            TrashKind.TRIP, "trips.trip",
            TrashKind.PLACE, "trips.place",
            TrashKind.STAY, "trips.stay",
            TrashKind.COST, "trips.cost");

    private static final List<TrashKind> PARTS = List.of(TrashKind.PLACE, TrashKind.STAY, TrashKind.COST);

    private final JdbcClient jdbcClient;
    private final ChangeParameters changeParameters;

    public JdbcTrashRepository(@Qualifier("tripsJdbcClient") JdbcClient jdbcClient, ChangeParameters changeParameters) {
        this.jdbcClient = jdbcClient;
        this.changeParameters = changeParameters;
    }

    @Override
    public List<TrashedEntry> all() {
        List<TrashedEntry> entries = new ArrayList<>(jdbcClient
                .sql("SELECT id, place, trashed_on FROM trips.trip WHERE trashed_on IS NOT NULL")
                .query((row, number) -> {
                    UUID id = row.getObject("id", UUID.class);
                    String place = row.getString("place");
                    return new TrashedEntry(
                            new TrashItem(TrashKind.TRIP, id),
                            place,
                            new TrashedTrip(id, place),
                            row.getObject("trashed_on", LocalDate.class));
                })
                .list());
        for (TrashKind kind : PARTS) {
            entries.addAll(jdbcClient
                    .sql("SELECT x.id, x.name, x.trashed_on, t.id AS trip_id, t.place FROM " + TABLES.get(kind)
                            + " x JOIN trips.trip t ON t.id = x.trip_id"
                            + " WHERE x.trashed_on IS NOT NULL AND t.trashed_on IS NULL")
                    .query((row, number) -> new TrashedEntry(
                            new TrashItem(kind, row.getObject("id", UUID.class)),
                            row.getString("name"),
                            new TrashedTrip(row.getObject("trip_id", UUID.class), row.getString("place")),
                            row.getObject("trashed_on", LocalDate.class)))
                    .list());
        }
        return entries;
    }

    @Override
    public boolean moveToTrash(Change<TrashItem> change) {
        return mark(change, true);
    }

    @Override
    public boolean restore(Change<TrashItem> change) {
        return mark(change, false);
    }

    @Override
    public void removeTrashedOnOrBefore(LocalDate day) {
        for (TrashKind kind : PARTS) {
            jdbcClient
                    .sql("DELETE FROM " + TABLES.get(kind) + " WHERE trashed_on <= :day")
                    .param("day", day)
                    .update();
        }
        jdbcClient
                .sql("DELETE FROM trips.trip WHERE trashed_on <= :day")
                .param("day", day)
                .update();
    }

    private boolean mark(Change<TrashItem> change, boolean toTrash) {
        TrashItem item = change.value();
        String condition = toTrash ? "trashed_on IS NULL" : "trashed_on IS NOT NULL";
        Map<String, Object> parameters = changeParameters.of(change);
        parameters.put("id", item.id());
        parameters.put("trashedOn", toTrash ? change.on() : null);
        int updated = jdbcClient
                .sql("UPDATE " + TABLES.get(item.kind()) + " SET trashed_on = CAST(:trashedOn AS DATE),"
                        + " version = version + 1, changed_by = :changedBy, changed_at = :changedAt"
                        + " WHERE id = :id AND " + condition)
                .params(parameters)
                .update();
        return updated == 1;
    }
}
