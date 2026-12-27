package com.sladamos.sport.infrastructure.persistence;

import com.sladamos.sport.domain.sailing.Cruise;
import com.sladamos.sport.domain.sailing.CruiseBoard;
import com.sladamos.sport.domain.sailing.CruiseDetails;
import com.sladamos.sport.domain.sailing.CruiseId;
import com.sladamos.sport.domain.sailing.CruisePeriod;
import com.sladamos.sport.domain.sailing.LogbookEntry;
import com.sladamos.sport.domain.sailing.LogbookEntryId;
import com.sladamos.sport.domain.sailing.LogbookNote;
import com.sladamos.sport.domain.sailing.SailingHours;
import com.sladamos.sport.domain.sailing.Waypoint;
import com.sladamos.sport.domain.sailing.Wind;
import com.sladamos.sport.domain.trash.TrashMark;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class SailingPersistenceMapper {

    public Cruise toCruise(CruiseJpaEntity entity) {
        CruisePeriod period = new CruisePeriod(entity.getStartsOn(), entity.getEndsOn());
        CruiseBoard board = new CruiseBoard(entity.getYacht(), entity.getRole(), entity.getSkipper(), entity.getCrew());
        SailingHours hours =
                new SailingHours(Optional.ofNullable(entity.getHours()), Optional.ofNullable(entity.getNightHours()));
        List<Waypoint> waypoints =
                entity.getWaypoints().stream().map(this::toWaypoint).toList();
        CruiseDetails details = new CruiseDetails(entity.getName(), period, board, hours, waypoints);
        List<LogbookEntry> logbook =
                entity.getLogbook().stream().map(this::toEntry).toList();
        TrashMark trash = new TrashMark(Optional.ofNullable(entity.getTrashedOn()));
        return new Cruise(new CruiseId(entity.getId()), details, logbook, trash);
    }

    public void copy(Cruise cruise, CruiseJpaEntity entity) {
        CruiseDetails details = cruise.details();
        CruiseBoard board = details.board();
        entity.setName(details.name());
        entity.setStartsOn(details.period().from());
        entity.setEndsOn(details.period().to());
        entity.setYacht(board.yacht());
        entity.setRole(board.role());
        entity.setSkipper(board.skipper());
        entity.setCrew(board.crew());
        entity.setHours(details.hours().total().orElse(null));
        entity.setNightHours(details.hours().atNight().orElse(null));
        entity.setTrashedOn(cruise.trash().trashedOn().orElse(null));
        entity.setWaypoints(details.waypoints().stream().map(this::valueOf).toList());
        entity.setLogbook(cruise.logbook().stream().map(this::valueOf).toList());
    }

    private Waypoint toWaypoint(CruiseWaypointJpaValue value) {
        return new Waypoint(value.latitude(), value.longitude(), value.name());
    }

    private CruiseWaypointJpaValue valueOf(Waypoint waypoint) {
        return new CruiseWaypointJpaValue(waypoint.latitude(), waypoint.longitude(), waypoint.name());
    }

    private LogbookEntry toEntry(LogbookEntryJpaValue value) {
        Wind wind = new Wind(value.windForce(), value.windDirection());
        LogbookNote note = new LogbookNote(value.writtenAt(), wind, Optional.ofNullable(value.course()), value.text());
        return new LogbookEntry(new LogbookEntryId(value.id()), note);
    }

    private LogbookEntryJpaValue valueOf(LogbookEntry entry) {
        LogbookNote note = entry.note();
        return new LogbookEntryJpaValue(
                entry.id().value(),
                note.at(),
                note.wind().force(),
                note.wind().direction(),
                note.course().orElse(null),
                note.text());
    }
}
